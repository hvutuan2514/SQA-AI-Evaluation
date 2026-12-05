"""Defects4J wrappers + unit workspace preparation (checkouts, B1 suite)."""
import csv, os, pathlib, re, shutil
from . import javasrc, jbuild
from .common import cfg, sh, unit_dir, read_json, write_json


def home():
    return pathlib.Path(os.environ.get("D4J_HOME", "/opt/defects4j"))


def d4j(args, cwd=None, timeout=1800):
    return sh([str(home() / "framework/bin/defects4j"), *args], cwd=cwd, timeout=timeout)


def active_bugs(project):
    p = home() / "framework/projects" / project / "active-bugs.csv"
    with open(p) as f:
        return [int(r["bug.id"]) for r in csv.DictReader(f)]


def checkout(project, bug, ver, wd):
    wd = pathlib.Path(wd)
    if (wd / ".defects4j.config").exists():
        return True
    shutil.rmtree(wd, ignore_errors=True)
    rc, out, err, _ = d4j(["checkout", "-p", project, "-v", f"{bug}{ver}", "-w", str(wd)])
    return rc == 0


def export(wd, prop):
    rc, out, err, _ = d4j(["export", "-p", prop, "-w", str(wd)])
    if rc != 0:
        raise RuntimeError(f"export {prop} failed: {err[:200]}")
    return out.strip()


def compile_wd(wd):
    rc, out, err, _ = d4j(["compile", "-w", str(wd)])
    return rc == 0


def nonblank_loc(path):
    return sum(1 for l in pathlib.Path(path).read_text(errors="ignore").splitlines() if l.strip())


def prepare_env(unit_id, project, bug):
    """Checkout buggy+fixed, compile both, cache paths/classpaths in work/<unit>/env.json."""
    ud = unit_dir(unit_id)
    env = read_json(ud / "env.json")
    if env:
        return env
    fixed, buggy = ud / "fixed", ud / "buggy"
    if not (checkout(project, bug, "f", fixed) and checkout(project, bug, "b", buggy)):
        return None
    if not (compile_wd(fixed) and compile_wd(buggy)):
        return None
    env = dict(
        fixed=str(fixed), buggy=str(buggy),
        src_dir=export(fixed, "dir.src.classes"), bin_dir=export(fixed, "dir.bin.classes"),
        tests_src=export(fixed, "dir.src.tests"),
        cp_fixed=export(fixed, "cp.test"), cp_buggy=export(buggy, "cp.test"),
        modified=export(fixed, "classes.modified").split(),
        trigger=export(fixed, "tests.trigger").split(),
    )
    write_json(ud / "env.json", env)
    return env


def find_b1_classes(tests_src, simple):
    """Existing test classes that directly target the unit (name contains the class's simple name)."""
    out = []
    root = pathlib.Path(tests_src)
    for f in sorted(root.rglob("*.java")):
        if simple in f.stem and "abstract class" not in f.read_text(errors="ignore"):
            txt = f.read_text(errors="ignore")
            if javasrc.count_tests(txt) > 0:
                pkg = javasrc.package_of(txt)
                out.append((f, (pkg + "." if pkg else "") + f.stem))
    return out


def build_b1(unit_id, env, target_simple):
    """B1 = existing human tests for the unit, bug-triggering test methods neutralised."""
    ud = unit_dir(unit_id)
    b1 = ud / "B1"
    shutil.rmtree(b1, ignore_errors=True)
    src = b1 / "src"
    shutil.copytree(env["fixed"] + "/" + env["tests_src"], src)
    removed = 0
    for trig in env["trigger"]:                         # "pkg.Class::method"
        cls, _, meth = trig.partition("::")
        f = src / (cls.replace(".", "/") + ".java")
        files = [f] if f.exists() else list(src.rglob("*.java"))   # inherited -> search all files
        for ff in files:
            txt = ff.read_text(errors="ignore")
            new, n = javasrc.neutralize_methods(txt, [meth])
            if n:
                ff.write_text(new); removed += n
                if ff == f:
                    break
    matched = find_b1_classes(src, target_simple)
    if not matched:
        return None, "no existing test class targets the unit"
    cp = env["cp_fixed"]
    ok, err = jbuild.compile_java([m[0] for m in matched], b1 / "bin", cp, sourcepath=src)
    if not ok:
        return None, "B1 does not compile: " + err[:200]
    classes = [m[1] for m in matched]
    rows = jbuild.run_suite(str(b1 / "bin") + ":" + cp, classes)
    npass = sum(r["status"] == "pass" for r in rows)
    nfail = sum(r["status"] == "fail" for r in rows)
    if nfail or npass == 0:
        return None, f"B1 not green on fixed version (pass={npass}, fail={nfail})"
    write_json(b1 / "classes.json", dict(classes=classes, removed_trigger_methods=removed, n_tests=npass))
    return dict(classes=classes, n_tests=npass, removed=removed), None
