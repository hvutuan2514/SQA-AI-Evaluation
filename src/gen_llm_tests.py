"""Step 2 (treatment T): generate k test suites per unit with the fixed prompt template.
Needs GEMINI_API_KEY. Usage: python -m src.gen_llm_tests [--unit Lang-33] [--force]
Everything (prompt, raw response, usage, latency) is logged to results/llm_log.jsonl."""
import argparse, json, os, pathlib, re, time
from . import javasrc, jbuild
from .common import ROOT, WORK, cfg, load_units, read_json, write_json

FENCE = re.compile(r"```(?:java)?\s*\n(.*?)```", re.S)


def build_prompt(unit, env):
    src = (pathlib.Path(env["fixed"]) / unit["src_rel"]).read_text(errors="ignore")
    tpl = (ROOT / cfg()["llm"]["prompt_template"]).read_text()
    sigs = "\n".join("- " + s for s in javasrc.public_signatures(src))
    return tpl.format(framework="JUnit 4", package=unit["package"], simple=unit["simple"],
                      signatures=sigs, source=src)


def call_llm(prompt):
    from google import genai
    from google.genai import types
    c = cfg()["llm"]
    client = genai.Client(api_key=os.environ["GEMINI_API_KEY"])
    kw = dict(max_output_tokens=c["max_output_tokens"])
    if c.get("temperature") is not None:
        kw["temperature"] = c["temperature"]
    try:
        kw["thinking_config"] = types.ThinkingConfig(thinking_level=c["thinking_level"])
    except Exception:
        pass
    last = None
    t0 = time.time()
    for attempt in range(4):
        try:
            r = client.models.generate_content(model=c["model"], contents=prompt,
                                               config=types.GenerateContentConfig(**kw))
            usage = getattr(r, "usage_metadata", None)
            fin = str(r.candidates[0].finish_reason) if r.candidates else "NO_CANDIDATE"
            return dict(text=r.text or "", seconds=time.time() - t0, finish_reason=fin,
                        usage=usage.model_dump() if usage else {})
        except Exception as e:
            msg = str(e)
            if "429" in msg and "PerDay" in msg:       # daily free-tier quota: stop cleanly, no retries
                raise SystemExit("Daily free-tier quota reached. Rerun after the reset; finished runs are kept.")
            last = e; time.sleep(2 ** attempt * 15 if "429" in msg else 2 ** attempt * 3)
    raise RuntimeError(f"LLM call failed: {last}")


def extract_code(text, unit):
    m = FENCE.findall(text)
    code = max(m, key=len) if m else text
    code = code.strip() + "\n"
    pkg = javasrc.package_of(code)
    if not pkg:
        code = f"package {unit['package']};\n\n" + code
    elif pkg != unit["package"]:
        code = re.sub(r"^\s*package\s+[\w.]+\s*;", f"package {unit['package']};", code, count=1, flags=re.M)
    return code


def main():
    ap = argparse.ArgumentParser(); ap.add_argument("--unit"); ap.add_argument("--force", action="store_true")
    a = ap.parse_args()
    k = cfg()["llm"]["k_runs"]
    log = open(ROOT / "results" / "llm_log.jsonl", "a")
    for u in load_units():
        if a.unit and u["id"] != a.unit:
            continue
        env = read_json(WORK / u["id"] / "env.json")
        prompt = build_prompt(u, env)
        for run in range(1, k + 1):
            rd = WORK / u["id"] / f"T_run{run}"
            if (rd / "raw_meta.json").exists() and not a.force:
                continue
            resp = call_llm(prompt)
            code = extract_code(resp["text"], u)
            cls = javasrc.public_class_name(code) or f"{u['simple']}LLMTest"
            f = rd / "raw" / (u["package"].replace(".", "/")) / f"{cls}.java"
            f.parent.mkdir(parents=True, exist_ok=True); f.write_text(code)
            truncated = "MAX_TOKENS" in resp["finish_reason"] or not FENCE.search(resp["text"])
            meta = dict(unit=u["id"], run=run, cls=cls, fqcn=f"{u['package']}.{cls}", file=str(f),
                        t_gen=resp["seconds"], finish_reason=resp["finish_reason"], usage=resp["usage"],
                        possibly_truncated=truncated, n_generated=javasrc.count_tests(code))
            write_json(rd / "raw_meta.json", meta)
            log.write(json.dumps(dict(meta, prompt=prompt, response=resp["text"], model=cfg()["llm"]["model"])) + "\n")
            log.flush()
            print(f"{u['id']} run{run}: {meta['n_generated']} tests, {resp['seconds']:.1f}s, {resp['finish_reason']}")


if __name__ == "__main__":
    main()