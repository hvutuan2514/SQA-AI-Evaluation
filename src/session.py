"""Timed human steps + finalisation of suites.

  python -m src.session validate-raw  Lang-33 1   # TVR of the raw LLM output (before any human repair)
  python -m src.session repair-start  Lang-33 1   # copies raw output to final/, starts 10-min clock
  python -m src.session repair-finish Lang-33 1   # stops clock, prunes still-broken tests, builds final/bin
  python -m src.session b2-start      Lang-33     # budget = mean(T_gen + T_repair) over the k runs
  python -m src.session b2-finish     Lang-33
Rule enforced: if the 10-minute repair limit is exceeded, human edits are discarded and the raw
suite is only auto-pruned (equivalent to 'could not be repaired within the limit')."""
import argparse, pathlib, shutil, time
from . import javasrc, jbuild
from .common import WORK, cfg, get_unit, read_json, write_json

SEP = ":"


def _env(uid):
    return read_json(WORK / uid / "env.json")


def finalize(uid, final_dir, fqcn, fname_path):
    """compile-salvage + prune failing on FIXED version; write final/bin + classes.json."""
    env, final_dir = _env(uid), pathlib.Path(final_dir)
    cp, binp = env["cp_fixed"], final_dir / "bin"
    s = jbuild.salvage_file(fname_path, cp, binp)
    if not s["compiled_ok"]:
        fname_path.write_text(f"package {fqcn.rsplit('.',1)[0]};\npublic class {fqcn.split('.')[-1]} {{}}\n")
        jbuild.compile_java([fname_path], binp, cp)
    p = jbuild.prune_failing(fname_path, cp, binp, fqcn.split(".")[-1], fqcn)
    jbuild.compile_java([fname_path], binp, cp)
    info = dict(classes=[fqcn], n_tests=javasrc.count_tests(fname_path.read_text()), **s, **p)
    write_json(final_dir / "classes.json", info)
    return info


def validate_raw(uid, run):
    meta = read_json(WORK / uid / f"T_run{run}" / "raw_meta.json")
    env, tmp = _env(uid), WORK / uid / f"T_run{run}" / "validate_tmp"
    shutil.rmtree(tmp, ignore_errors=True); tmp.mkdir(parents=True)
    f = tmp / pathlib.Path(meta["file"]).name
    shutil.copy(meta["file"], f)
    n = javasrc.count_tests(f.read_text())
    whole_ok, _ = jbuild.compile_java([f], tmp / "bin0", env["cp_fixed"])
    s = jbuild.salvage_file(f, env["cp_fixed"], tmp / "bin")
    v = 0
    if s["compiled_ok"]:
        rows = jbuild.run_suite(f"{tmp/'bin'}{SEP}{env['cp_fixed']}", [meta["fqcn"]])
        v = sum(r["status"] == "pass" for r in rows)
    out = dict(n_generated=n, n_valid=v, tvr=(v / n if n else 0.0), compiled_as_generated=whole_ok)
    write_json(WORK / uid / f"T_run{run}" / "raw_validity.json", out)
    print(out)


def repair_start(uid, run):
    rd = WORK / uid / f"T_run{run}"
    meta = read_json(rd / "raw_meta.json")
    dst = rd / "final" / "src" / pathlib.Path(meta["file"]).relative_to(rd / "raw")
    dst.parent.mkdir(parents=True, exist_ok=True); shutil.copy(meta["file"], dst)
    write_json(rd / "session.json", dict(start=time.time(), file=str(dst)))
    lim = cfg()["repair_limit_seconds"]
    print(f"Edit ONLY this file:\n  {dst}\nClock started. Limit: {lim//60} minutes "
          f"(deadline {time.strftime('%H:%M:%S', time.localtime(time.time()+lim))}).")


def repair_finish(uid, run):
    rd, lim = WORK / uid / f"T_run{run}", cfg()["repair_limit_seconds"]
    ses, meta = read_json(rd / "session.json"), read_json(rd / "raw_meta.json")
    elapsed, f = time.time() - ses["start"], pathlib.Path(ses["file"])
    over = elapsed > lim
    if over:
        shutil.copy(meta["file"], f)
        print(f"!! {elapsed/60:.1f} min > limit: human edits DISCARDED, raw suite auto-pruned only.")
    info = finalize(uid, rd / "final", meta["fqcn"], f)
    write_json(rd / "session.json", dict(ses, t_repair=min(elapsed, lim), elapsed_raw=elapsed, over_limit=over, **info))
    print(f"t_repair={min(elapsed, lim):.0f}s, kept {info['n_tests']} tests")


def b2_budget(uid):
    ts = []
    for r in range(1, cfg()["llm"]["k_runs"] + 1):
        rd = WORK / uid / f"T_run{r}"
        m, s = read_json(rd / "raw_meta.json"), read_json(rd / "session.json")
        if not (m and s and "t_repair" in s):
            raise SystemExit(f"T run {r} of {uid} is not finished; finish all T runs before B2")
        ts.append(m["t_gen"] + s["t_repair"])
    return sum(ts) / len(ts)


def b2_start(uid):
    u, bd = get_unit(uid), b2_budget(uid)
    cls = f"{u['simple']}B2Test"
    f = WORK / uid / "B2" / "final" / "src" / u["package"].replace(".", "/") / f"{cls}.java"
    f.parent.mkdir(parents=True, exist_ok=True)
    if not f.exists():
        f.write_text(f"package {u['package']};\n\nimport org.junit.Test;\nimport static org.junit.Assert.*;\n\n"
                     f"public class {cls} {{\n    // write JUnit 4 tests for {u['fqcn']} here\n}}\n")
    write_json(WORK / uid / "B2" / "session.json", dict(start=time.time(), file=str(f), budget=bd, fqcn=f"{u['package']}.{cls}"))
    print(f"Budget: {bd/60:.1f} min. Use ONLY the FIXED source: {WORK/uid/'fixed'/u['src_rel']}\n"
          f"Do NOT open bug reports, trigger tests, or the buggy checkout. No AI tools.\nEdit: {f}")


def b2_finish(uid):
    ses = read_json(WORK / uid / "B2" / "session.json")
    elapsed = time.time() - ses["start"]
    info = finalize(uid, WORK / uid / "B2" / "final", ses["fqcn"], pathlib.Path(ses["file"]))
    write_json(WORK / uid / "B2" / "session.json", dict(ses, t_b2=elapsed, overrun_s=max(0, elapsed - ses["budget"]), **info))
    print(f"elapsed {elapsed/60:.1f} min vs budget {ses['budget']/60:.1f} min; kept {info['n_tests']} tests")


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("cmd", choices=["validate-raw", "repair-start", "repair-finish", "b2-start", "b2-finish"])
    ap.add_argument("unit"); ap.add_argument("run", nargs="?", type=int)
    a = ap.parse_args()
    {"validate-raw": lambda: validate_raw(a.unit, a.run), "repair-start": lambda: repair_start(a.unit, a.run),
     "repair-finish": lambda: repair_finish(a.unit, a.run), "b2-start": lambda: b2_start(a.unit),
     "b2-finish": lambda: b2_finish(a.unit)}[a.cmd]()
