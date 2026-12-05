"""Inter-coder agreement (Cohen's kappa) for the thematic coding.
Input: two CSVs (coderA.csv, coderB.csv) with columns: segment_id, codes  (codes = ';'-separated labels, may be empty)
Output: per-code kappa and the mean. Usage: python interviews/kappa.py coderA.csv coderB.csv"""
import sys, pandas as pd
from sklearn.metrics import cohen_kappa_score

a, b = (pd.read_csv(p).fillna("") for p in sys.argv[1:3])
m = a.merge(b, on="segment_id", suffixes=("_a", "_b"))
split = lambda s: {x.strip() for x in s.split(";") if x.strip()}
codes = sorted(set().union(*m.codes_a.map(split), *m.codes_b.map(split)))
ks = {}
for c in codes:
    ya, yb = [int(c in split(s)) for s in m.codes_a], [int(c in split(s)) for s in m.codes_b]
    ks[c] = cohen_kappa_score(ya, yb) if len(set(ya + yb)) > 1 else float("nan")
for c, k in ks.items():
    print(f"{c:25s} kappa = {k:.3f}")
valid = [k for k in ks.values() if k == k]
print(f"\nmean kappa over {len(valid)} codes = {sum(valid)/len(valid):.3f}   (>=0.61 substantial, >=0.81 almost perfect; Landis & Koch)")
