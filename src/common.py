"""Shared helpers: config, subprocess wrapper, paths."""
import json, os, pathlib, subprocess, time
import yaml

ROOT = pathlib.Path(__file__).resolve().parent.parent
WORK = ROOT / "work"
RESULTS = ROOT / "results"
RAW = RESULTS / "raw"


def cfg():
    with open(ROOT / "config.yaml") as f:
        return yaml.safe_load(f)


def sh(cmd, cwd=None, timeout=None, env=None):
    """Run a command; never raises. Returns (returncode, stdout, stderr, seconds)."""
    t0 = time.time()
    try:
        p = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True,
                           timeout=timeout, env={**os.environ, **(env or {})})
        return p.returncode, p.stdout, p.stderr, time.time() - t0
    except subprocess.TimeoutExpired as e:
        out = (e.stdout or b"").decode() if isinstance(e.stdout, bytes) else (e.stdout or "")
        return 124, out, "TIMEOUT", time.time() - t0


def read_json(p, default=None):
    p = pathlib.Path(p)
    return json.loads(p.read_text()) if p.exists() else default


def write_json(p, obj):
    p = pathlib.Path(p)
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(obj, indent=2))


def unit_dir(unit_id):
    return WORK / unit_id


def load_units():
    return read_json(ROOT / "data" / "units.json", [])


def get_unit(unit_id):
    for u in load_units():
        if u["id"] == unit_id:
            return u
    raise SystemExit(f"unknown unit {unit_id}; run select_units first")
