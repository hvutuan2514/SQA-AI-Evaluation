"""Writes a FAKE unit_metrics.csv (random numbers!) to test that analyze.py runs end-to-end.
NEVER use its output in the paper or slides. Output path contains 'synthetic' so figures get a red watermark."""
import sys, numpy as np, pandas as pd
rng = np.random.default_rng(0); rows = []
for p in ["Lang", "Csv", "Cli"]:
    for i in range(5):
        u = f"{p}-{i+1}"; base = rng.uniform(.5, .9)
        rows.append(dict(unit=u, project=p, loc=200, condition="B1", cov_line=base, cov_branch=base-.1, mutation_score=base-.15, bug_detected=0, bug_frac=0, n_tests=20))
        rows.append(dict(unit=u, project=p, condition="B2", cov_line=base-.05, cov_branch=base-.15, mutation_score=base-.2, bug_detected=int(rng.random() < .4), bug_frac=0, n_tests=9, time_total=600))
        tg, tr = rng.uniform(10, 40), rng.uniform(120, 600)
        rows.append(dict(unit=u, project=p, condition="T", cov_line=base+.03, cov_branch=base-.05, mutation_score=base-.18, bug_detected=int(rng.random() < .5), bug_frac=.5, n_tests=12, validity=rng.uniform(.4, 1), time_gen=tg, time_repair=tr, time_total=tg+tr, n_runs=3, any_truncated=0))
out = sys.argv[1]; pd.DataFrame(rows).to_csv(out, index=False); print("wrote", out)
