"""javac / JUnit execution / automatic salvage of test files."""
import json, pathlib, re, shutil
from . import javasrc
from .common import cfg, sh

CP_SEP = ":"


def compile_java(files, out_dir, classpath, sourcepath=None):
    """Compile `files` into out_dir. Returns (ok, stderr)."""
    out_dir = pathlib.Path(out_dir)
    shutil.rmtree(out_dir, ignore_errors=True)
    out_dir.mkdir(parents=True)
    cmd = ["javac", *cfg()["javac_flags"], "-Xmaxerrs", "500", "-d", str(out_dir), "-cp", classpath]
    if sourcepath:
        cmd += ["-sourcepath", str(sourcepath)]
    cmd += [str(f) for f in files]
    rc, out, err, _ = sh(cmd, timeout=300)
    return rc == 0, err


def suite_runner_cp():
    return cfg()["tools"]["suite_runner_dir"]


def run_suite(classpath, classes, extra_jvm=None, timeout=None):
    """Run JUnit classes via SuiteRunner. Returns list of {class, method, status, msg}."""
    c = cfg()
    cmd = ["java", f"-Xmx{c['measure']['jvm_xmx']}", *(extra_jvm or []),
           "-cp", classpath + CP_SEP + suite_runner_cp(), "SuiteRunner", *classes]
    rc, out, err, _ = sh(cmd, timeout=timeout or c["measure"]["suite_timeout_s"])
    rows = []
    for line in out.splitlines():
        line = line.strip()
        if line.startswith("{") and line.endswith("}"):
            try:
                rows.append(json.loads(line))
            except json.JSONDecodeError:
                pass
    if rc == 124:                                   # timeout -> treat whole run as failed
        rows.append({"class": "<suite>", "method": "<timeout>", "status": "fail", "msg": "TIMEOUT"})
    return rows


LINKAGE = ("NoSuchMethodError", "NoSuchFieldError", "NoClassDefFoundError",
           "IncompatibleClassChangeError", "VerifyError", "AbstractMethodError")


def is_linkage_failure(row):
    return row["status"] == "fail" and any(k in row.get("msg", "") for k in LINKAGE)


def error_lines(stderr):
    return sorted({int(m.group(2)) for m in re.finditer(r"^(.+?\.java):(\d+): error:", stderr, re.M)})


def salvage_file(path, classpath, tmp_out, sourcepath=None, max_iter=8):
    """Iteratively drop test methods that cause compile errors. Rewrites `path` in place.
    Returns dict(n_total, dropped_compile, compiled_ok)."""
    path = pathlib.Path(path)
    src = path.read_text()
    n_total = javasrc.count_tests(src)
    dropped = 0
    for _ in range(max_iter):
        ok, err = compile_java([path], tmp_out, classpath, sourcepath)
        if ok:
            return dict(n_total=n_total, dropped_compile=dropped, compiled_ok=True)
        lines = [l for l in error_lines(err)]
        tms = javasrc.test_methods(path.read_text())
        bad = {i for i, t in enumerate(tms) for l in lines if t["line_start"] <= l <= t["line_end"]}
        inside = {l for l in lines if any(t["line_start"] <= l <= t["line_end"] for t in tms)}
        if not bad or set(lines) - inside:          # an error outside any test method -> unsalvageable
            return dict(n_total=n_total, dropped_compile=dropped, compiled_ok=False)
        path.write_text(javasrc.remove_methods_by_index(path.read_text(), bad))
        dropped += len(bad)
    return dict(n_total=n_total, dropped_compile=dropped, compiled_ok=False)


def prune_failing(path, classpath, bin_dir, simple_class, fqcn):
    """After compile-salvage: run the class on the FIXED version and delete tests that fail.
    Returns dict(n_kept, n_removed_failing)."""
    path = pathlib.Path(path)
    removed = 0
    for _ in range(3):
        rows = run_suite(bin_dir.as_posix() + CP_SEP + classpath, [fqcn])
        tms = javasrc.test_methods(path.read_text())
        failing = {r["method"] for r in rows if r["status"] == "fail"}
        if any(r["method"] in ("<load>", "<timeout>") for r in rows if r["status"] == "fail"):
            path.write_text(javasrc.remove_methods(path.read_text(), [t["name"] for t in tms]))
            removed += len(tms); break
        if not failing:
            break
        idx = {i for i, t in enumerate(tms) if t["name"] in failing}
        path.write_text(javasrc.remove_methods_by_index(path.read_text(), idx))
        removed += len(idx)
        ok, _ = compile_java([path], bin_dir, classpath)
        if not ok:
            break
    return dict(n_removed_failing=removed, n_kept=javasrc.count_tests(path.read_text()))
