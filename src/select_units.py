"""Step 1 (faster): cheap filters first, incremental saves, resumable."""
import random, re
from . import d4j
from .common import ROOT, cfg, read_json, write_json


def modified_from_info(project, bug):
    rc, out, err, _ = d4j.d4j(["info", "-p", project, "-b", str(bug)], timeout=120)
    if rc != 0:
        return None
    m = re.search(r"List of modified sources:\s*\n(.*?)(?:\n-{5,}|\Z)", out, re.S)
    if not m:
        return None
    return re.findall(r"^\s*-\s+([A-Za-z_][\w.$]*)\s*$", m.group(1), re.M)


def main():
    c = cfg()
    rng = random.Random(c["seed"])
    units = read_json(ROOT / "data" / "units.json", [])
    done = {u["id"] for u in units}
    log = read_json(ROOT / "data" / "selection_log.json", [])
    seen = {l["unit"] for l in log}
    for proj in c["projects"]:
        ids = d4j.active_bugs(proj)
        rng.shuffle(ids)
        kept = sum(u["project"] == proj for u in units)
        for bug in ids:
            if kept >= c["units_per_project"]:
                break
            uid = f"{proj}-{bug}"
            if uid in done or uid in seen:
                continue
            def reject(why):
                log.append(dict(unit=uid, kept=False, reason=why)); seen.add(uid)
                write_json(ROOT / "data" / "selection_log.json", log); print(f"[skip] {uid}: {why}")
            mod = modified_from_info(proj, bug)               # seconds, no checkout
            if mod is not None and len(mod) != 1:
                reject(f"{len(mod)} modified classes"); continue
            fixed = ROOT / "work" / uid / "fixed"
            if not d4j.checkout(proj, bug, "f", fixed):         # fixed version only
                reject("checkout failed"); continue
            fq = mod[0] if mod else None
            src_dir = d4j.export(fixed, "dir.src.classes")
            if fq is None:
                m2 = d4j.export(fixed, "classes.modified").split()
                if len(m2) != 1:
                    reject(f"{len(m2)} modified classes"); continue
                fq = m2[0]
            f = fixed / src_dir / (fq.replace(".", "/") + ".java")
            if not f.exists():
                reject("source file not found"); continue
            if fq in {u["fqcn"] for u in units}:                # NEW: one unit per class
                reject("class already used by another unit"); continue
            loc = d4j.nonblank_loc(f)
            if loc > c["max_class_loc"]:
                reject(f"class too large ({loc} LOC)"); continue
            env = d4j.prepare_env(uid, proj, bug)               # buggy checkout + compile only now
            if not env:
                reject("buggy checkout/compile failed"); continue
            simple = fq.split(".")[-1]
            b1, why = d4j.build_b1(uid, env, simple)
            if not b1:
                reject(why); continue
            units.append(dict(id=uid, project=proj, bug=bug, fqcn=fq, simple=simple,
                              package=fq.rsplit(".", 1)[0], loc=loc,
                              src_rel=str(f.relative_to(fixed)), b1_classes=b1["classes"],
                              b1_tests=b1["n_tests"], trigger=env["trigger"]))
            kept += 1
            write_json(ROOT / "data" / "units.json", units)     # save after every kept unit
            log.append(dict(unit=uid, kept=True)); write_json(ROOT / "data" / "selection_log.json", log)
            print(f"[keep] {uid} {fq} ({loc} LOC)")
    print(f"\n{len(units)} units in data/units.json")


if __name__ == "__main__":
    main()