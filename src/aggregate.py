"""Merge raw measurements + timing sessions into results/unit_metrics.csv
(one row per unit x condition; T is averaged over its k runs BEFORE analysis, as in the paper).
bug_detected for T is a MAJORITY vote over runs (>= ceil(k/2)) for McNemar; the raw fraction is kept too."""
import math, pandas as pd
from .common import RAW, RESULTS, WORK, cfg, load_units, read_json


def main():
    k, rows = cfg()["llm"]["k_runs"], []
    for u in load_units():
        uid = u["id"]
        base = dict(unit=uid, project=u["project"], loc=u["loc"])
        r = read_json(RAW / f"{uid}__B1.json")
        if r:
            rows.append(dict(base, condition="B1", cov_line=r["cov_line"], cov_branch=r["cov_branch"],
                             mutation_score=r["mutation_score"], bug_detected=r["bug_detected"],
                             bug_frac=r["bug_detected"], n_tests=r["n_tests_run"]))
        r, s = read_json(RAW / f"{uid}__B2.json"), read_json(WORK / uid / "B2" / "session.json")
        if r and s:
            rows.append(dict(base, condition="B2", cov_line=r["cov_line"], cov_branch=r["cov_branch"],
                             mutation_score=r["mutation_score"], bug_detected=r["bug_detected"],
                             bug_frac=r["bug_detected"], n_tests=r["n_tests_run"], time_total=s["t_b2"],
                             budget=s["budget"]))
        runs = []
        for i in range(1, k + 1):
            r, m = read_json(RAW / f"{uid}__T__run{i}.json"), read_json(WORK / uid / "T_run%d" % i / "raw_meta.json")
            s, v = read_json(WORK / uid / f"T_run{i}" / "session.json"), read_json(WORK / uid / f"T_run{i}" / "raw_validity.json")
            if r and m and s and v:
                runs.append(dict(r=r, t_gen=m["t_gen"], t_rep=s["t_repair"], tvr=v["tvr"], trunc=m["possibly_truncated"]))
        if runs:
            df = pd.DataFrame([dict(cov_line=x["r"]["cov_line"], cov_branch=x["r"]["cov_branch"],
                                    mutation_score=x["r"]["mutation_score"], bug=x["r"]["bug_detected"],
                                    t_gen=x["t_gen"], t_rep=x["t_rep"], tvr=x["tvr"], n_tests=x["r"]["n_tests_run"],
                                    trunc=x["trunc"]) for x in runs])
            frac = df.bug.mean()
            rows.append(dict(base, condition="T", cov_line=df.cov_line.mean(), cov_branch=df.cov_branch.mean(),
                             mutation_score=df.mutation_score.mean(), bug_frac=frac,
                             bug_detected=int(df.bug.sum() >= math.ceil(len(df) / 2)), n_tests=df.n_tests.mean(),
                             validity=df.tvr.mean(), time_gen=df.t_gen.mean(), time_repair=df.t_rep.mean(),
                             time_total=(df.t_gen + df.t_rep).mean(), n_runs=len(df), any_truncated=int(df.trunc.any())))
    out = pd.DataFrame(rows)
    out.to_csv(RESULTS / "unit_metrics.csv", index=False)
    print(out.groupby("condition").size())


if __name__ == "__main__":
    main()
