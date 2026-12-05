"""Identical measurement pipeline for every condition (B1, B2, T):
coverage (JaCoCo) + mutation score (PIT) + bug detection + validity.
Usage: python -m src.measure --unit Lang-33 --cond T --run 1
       python -m src.measure --all            (every unit/condition that has a finished suite)"""
import argparse, csv, pathlib, shutil, xml.etree.ElementTree as ET
from . import jbuild
from .common import RAW, WORK, cfg, get_unit, load_units, read_json, sh, write_json

SEP = ":"


def suite_dir(unit_id, cond, run=None):
    base = WORK / unit_id
    return base / "B1" if cond == "B1" else base / (f"T_run{run}" if cond == "T" else "B2") / "final"


def raw_path(unit_id, cond, run=None):
    return RAW / f"{unit_id}__{cond}{'' if run is None else f'__run{run}'}.json"


def jacoco_coverage(exec_file, bin_dir, src_dir, target, workdir):
    c = cfg()["tools"]
    csv_out = pathlib.Path(workdir) / "jacoco.csv"
    rc, out, err, _ = sh(["java", "-jar", c["jacoco_cli"], "report", str(exec_file),
                          "--classfiles", str(bin_dir), "--sourcefiles", str(src_dir),
                          "--csv", str(csv_out)], timeout=300)
    if rc != 0 or not csv_out.exists():
        return None
    tot = dict(LINE_M=0, LINE_C=0, BR_M=0, BR_C=0)
    for r in csv.DictReader(open(csv_out)):
        name = r["PACKAGE"] + "." + r["CLASS"]
        if name == target or name.startswith(target + "$"):
            tot["LINE_M"] += int(r["LINE_MISSED"]); tot["LINE_C"] += int(r["LINE_COVERED"])
            tot["BR_M"] += int(r["BRANCH_MISSED"]); tot["BR_C"] += int(r["BRANCH_COVERED"])
    lt, bt = tot["LINE_M"] + tot["LINE_C"], tot["BR_M"] + tot["BR_C"]
    return dict(line=tot["LINE_C"] / lt if lt else None, branch=tot["BR_C"] / bt if bt else None)


def run_pit(unit, env, bin_dir, test_classes, workdir):
    c, t = cfg()["measure"], cfg()["tools"]
    out = pathlib.Path(workdir) / "pit"
    shutil.rmtree(out, ignore_errors=True)
    cp_entries = [e for e in ([str(bin_dir)] + env["cp_fixed"].split(SEP)) if e and pathlib.Path(e).exists()]
    cmd = ["java", f"-Xmx{c['jvm_xmx']}", "-cp", t["pit_lib"] + "/*",
           "org.pitest.mutationtest.commandline.MutationCoverageReport",
           "--reportDir", str(out), "--targetClasses", f"{unit['fqcn']},{unit['fqcn']}$*",
           "--targetTests", ",".join(test_classes),
           "--sourceDirs", f"{env['fixed']}/{env['src_dir']}",
           "--classPath", ",".join(cp_entries), "--outputFormats", "XML",
           "--timestampedReports", "false", "--threads", str(c["pit_threads"]),
           "--mutators", c["pit_mutators"]]
    rc, so, se, secs = sh(cmd, timeout=c["pit_timeout_s"])
    xml = out / "mutations.xml"
    if rc != 0 or not xml.exists():
        return None, f"PIT failed rc={rc}: {(se or so)[-400:]}"
    mutants = {}
    for m in ET.parse(xml).getroot().iter("mutation"):
        g = lambda tag: (m.findtext(tag) or "")
        key = "|".join(g(x) for x in ("mutatedClass", "mutatedMethod", "methodDescription",
                                      "lineNumber", "mutator", "index", "block"))
        mutants[key] = m.get("status")
    return mutants, None


def measure(unit_id, cond, run=None):
    c = cfg()
    unit, env = get_unit(unit_id), read_json(WORK / unit_id / "env.json")
    sd = suite_dir(unit_id, cond, run)
    info = read_json(sd / "classes.json")
    if not info:
        raise SystemExit(f"no finished suite at {sd}")
    classes, bin_dir = info["classes"], sd / "bin"
    if info.get("n_tests", 1) == 0:                      # empty suite: nothing to run, all metrics are 0
        res = dict(unit=unit_id, project=get_unit(unit_id)["project"], condition=cond, run=run, n_tests_run=0,
                   n_pass_fixed=0, cov_line=0.0, cov_branch=0.0, bug_revealing_tests=[], bug_detected=0,
                   mutation_score=0.0, n_mutants=None, empty_suite=True)
        write_json(raw_path(unit_id, cond, run), res); return res
    work = WORK / unit_id / f"measure_{cond}{'' if run is None else run}"
    shutil.rmtree(work, ignore_errors=True); work.mkdir(parents=True)
    cp_f, cp_b = f"{bin_dir}{SEP}{env['cp_fixed']}", f"{bin_dir}{SEP}{env['cp_buggy']}"
    res = dict(unit=unit_id, project=unit["project"], condition=cond, run=run)

    # 1) fixed version + JaCoCo
    exec_f = work / "jacoco.exec"
    agent = f"-javaagent:{c['tools']['jacoco_agent']}=destfile={exec_f},includes={unit['fqcn']}*"
    fixed_rows = jbuild.run_suite(cp_f, classes, extra_jvm=[agent])
    res["n_tests_run"] = sum(r["status"] in ("pass", "fail") for r in fixed_rows)
    res["n_pass_fixed"] = sum(r["status"] == "pass" for r in fixed_rows)
    cov = jacoco_coverage(exec_f, f"{env['fixed']}/{env['bin_dir']}", f"{env['fixed']}/{env['src_dir']}",
                          unit["fqcn"], work) if exec_f.exists() else None
    res["cov_line"], res["cov_branch"] = (cov["line"], cov["branch"]) if cov else (None, None)

    # 2) buggy version -> bug detection (pass on fixed AND fail on buggy; linkage errors ignored)
    buggy_rows = jbuild.run_suite(cp_b, classes)
    fx = {(r["class"], r["method"]): r["status"] for r in fixed_rows}
    revealing = [k for k in fx if fx[k] == "pass" and any(
        (b["class"], b["method"]) == k and b["status"] == "fail" and not jbuild.is_linkage_failure(b)
        for b in buggy_rows)]
    res["bug_revealing_tests"] = [f"{a}#{b}" for a, b in revealing]
    res["bug_detected"] = int(len(revealing) > 0)
    res["buggy_timeout"] = any(r["method"] == "<timeout>" for r in buggy_rows)
    res["linkage_failures_buggy"] = sum(jbuild.is_linkage_failure(r) for r in buggy_rows)

    # 3) mutation testing on fixed version
    mutants, err = run_pit(unit, env, bin_dir, classes, work)
    if mutants is None:
        res.update(mutation_score=None, n_mutants=None, pit_error=err)
    else:
        det, exc = set(c["measure"]["detected_statuses"]), set(c["measure"]["excluded_statuses"])
        M = {k: s for k, s in mutants.items() if s not in exc}
        K = [k for k, s in M.items() if s in det]
        res.update(mutation_score=len(K) / len(M) if M else None, n_mutants=len(M), n_killed=len(K),
                   mutant_status=mutants)
    write_json(raw_path(unit_id, cond, run), res)
    print(f"{unit_id} {cond} run={run}: cov={res['cov_line']} MS={res['mutation_score']} BD={res['bug_detected']}")
    return res


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--unit"); ap.add_argument("--cond", choices=["B1", "B2", "T"])
    ap.add_argument("--run", type=int); ap.add_argument("--all", action="store_true")
    a = ap.parse_args()
    if a.all:
        k = cfg()["llm"]["k_runs"]
        for u in load_units():
            jobs = [("B1", None), ("B2", None)] + [("T", r) for r in range(1, k + 1)]
            for cond, run in jobs:
                if (suite_dir(u["id"], cond, run) / "classes.json").exists() and not raw_path(u["id"], cond, run).exists():
                    measure(u["id"], cond, run)
    else:
        measure(a.unit, a.cond, a.run)


if __name__ == "__main__":
    main()
