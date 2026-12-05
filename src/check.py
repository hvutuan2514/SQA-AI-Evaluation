"""Quick self-check while repairing / writing tests. NOT timed, changes nothing.
  python3 -m src.check Csv-9 1      # the LLM repair file of run 1
  python3 -m src.check Csv-9 B2     # the group-written B2 file
Compiles the file you are editing, runs it on the FIXED version, and lists compile errors / failing tests."""
import pathlib, sys, tempfile
from . import jbuild
from .common import WORK, read_json


def main():
    uid, which = sys.argv[1], sys.argv[2]
    env = read_json(WORK / uid / "env.json")
    if which.upper() == "B2":
        ses = read_json(WORK / uid / "B2" / "session.json"); fqcn = ses["fqcn"]
    else:
        rd = WORK / uid / f"T_run{which}"
        ses, fqcn = read_json(rd / "session.json"), read_json(rd / "raw_meta.json")["fqcn"]
    f = pathlib.Path(ses["file"])
    tmp = pathlib.Path(tempfile.mkdtemp())
    ok, err = jbuild.compile_java([f], tmp / "bin", env["cp_fixed"])
    if not ok:
        print("DOES NOT COMPILE:\n" + err[:3000]); return
    rows = jbuild.run_suite(f"{tmp/'bin'}:{env['cp_fixed']}", [fqcn])
    bad = [r for r in rows if r["status"] == "fail"]
    print(f"Compiles OK. {sum(r['status']=='pass' for r in rows)} pass, {len(bad)} fail")
    for r in bad:
        print("  FAIL", r["method"], "-", r["msg"][:160])
    if not bad:
        print("Nothing left to fix.")


if __name__ == "__main__":
    main()