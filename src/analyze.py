"""Paired statistics, tables, figures, and LaTeX macros for the paper.
Usage: python -m src.analyze [--input results/unit_metrics.csv] [--outdir results]
Tests (Holm-corrected as ONE family):
  Wilcoxon signed-rank (paired, two-sided) on cov_line and mutation_score for T-B1, T-B2, B2-B1
  McNemar (exact) on bug detection T vs B2 only (B1 cannot detect the target bug by construction)
Reported: median paired difference + percentile-bootstrap 95% CI, rank-biserial effect size, per-project medians."""
import argparse, pathlib, re, numpy as np, pandas as pd
from scipy import stats
from statsmodels.stats.contingency_tables import mcnemar
from statsmodels.stats.multitest import multipletests
import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt
from .common import cfg

COND = ["B1", "B2", "T"]
LABEL = {"B1": "B1 (existing)", "B2": "B2 (group, equal time)", "T": "T (LLM + repair)"}
NUM = {"1": "One", "2": "Two", "3": "Three"}


def macro(name):                       # LaTeX macro names can't contain digits
    return "res" + re.sub(r"[0-9]", lambda m: NUM[m.group()], re.sub(r"[^A-Za-z0-9]", "", name))


def boot_ci(d, n, seed=7):
    rng = np.random.default_rng(seed)
    meds = [np.median(rng.choice(d, len(d), replace=True)) for _ in range(n)]
    return np.percentile(meds, [2.5, 97.5])


def rank_biserial(d):
    d = d[d != 0]
    if len(d) == 0:
        return 0.0
    r = stats.rankdata(np.abs(d)); wp, wm = r[d > 0].sum(), r[d < 0].sum()
    return (wp - wm) / (wp + wm)


def wide(df, col):
    return df.pivot(index="unit", columns="condition", values=col)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--input", default="results/unit_metrics.csv"); ap.add_argument("--outdir", default="results")
    a = ap.parse_args()
    c = cfg()["stats"]
    df = pd.read_csv(a.input); out = pathlib.Path(a.outdir); (out / "figures").mkdir(parents=True, exist_ok=True)
    synthetic = "synthetic" in a.input.lower()
    M = {}                                                         # macro dict
    rows = []
    # ---- Wilcoxon family
    for metric in ["cov_line", "mutation_score"]:
        w = wide(df, metric).dropna()
        for a_, b_ in [("T", "B1"), ("T", "B2"), ("B2", "B1")]:
            d = (w[a_] - w[b_]).values
            try:
                p = stats.wilcoxon(d, zero_method="wilcox").pvalue if np.any(d != 0) else 1.0
            except ValueError:
                p = 1.0
            lo, hi = boot_ci(d, c["bootstrap_resamples"])
            rows.append(dict(metric=metric, contrast=f"{a_} - {b_}", n=len(d), median_diff=np.median(d),
                             ci_lo=lo, ci_hi=hi, effect_rbc=rank_biserial(d), p_raw=p, test="Wilcoxon"))
    # ---- McNemar T vs B2
    bd = wide(df, "bug_detected").dropna(subset=["T", "B2"])
    b = int(((bd["T"] == 1) & (bd["B2"] == 0)).sum()); cc = int(((bd["T"] == 0) & (bd["B2"] == 1)).sum())
    both, neither = int(((bd["T"] == 1) & (bd["B2"] == 1)).sum()), int(((bd["T"] == 0) & (bd["B2"] == 0)).sum())
    pm = mcnemar([[both, b], [cc, neither]], exact=True).pvalue if (b + cc) > 0 else 1.0
    rows.append(dict(metric="bug_detected", contrast="T vs B2", n=len(bd), median_diff=(bd["T"].sum() - bd["B2"].sum()) / len(bd),
                     ci_lo=np.nan, ci_hi=np.nan, effect_rbc=np.nan, p_raw=pm, test="McNemar (exact)"))
    res = pd.DataFrame(rows)
    res["p_holm"] = multipletests(res.p_raw, alpha=c["alpha"], method="holm")[1]
    res["significant"] = res.p_holm < c["alpha"]
    res.to_csv(out / "stats_summary.csv", index=False)

    # ---- descriptive
    desc = df.groupby("condition").agg(cov_line=("cov_line", "median"), cov_branch=("cov_branch", "median"),
                                       mutation_score=("mutation_score", "median"), bug_detected=("bug_detected", "sum"),
                                       n=("unit", "nunique")).reindex(COND)
    byproj = df.groupby(["project", "condition"]).agg(cov_line=("cov_line", "median"),
                                                     mutation_score=("mutation_score", "median"),
                                                     bug_detected=("bug_detected", "sum"), n=("unit", "nunique"))
    byproj.to_csv(out / "by_project.csv"); desc.to_csv(out / "descriptive.csv")
    T = df[df.condition == "T"]
    for cnd in COND:
        for m_ in ["cov_line", "cov_branch", "mutation_score"]:
            M[macro(f"{m_}Med{cnd}")] = f"{100*desc.loc[cnd, m_]:.1f}\\%"
    M[macro("bugDetT")], M[macro("bugDetB2")] = str(int(desc.loc["T", "bug_detected"])), str(int(desc.loc["B2", "bug_detected"]))
    M[macro("nUnits")] = str(int(desc.loc["T", "n"]))
    M[macro("tvrMean")] = f"{100*T.validity.mean():.1f}\\%"
    M[macro("tGenMin")], M[macro("tRepMin")], M[macro("tTotMin")] = (f"{T.time_gen.mean()/60:.1f}", f"{T.time_repair.mean()/60:.1f}", f"{T.time_total.mean()/60:.1f}")
    M[macro("mcnemarB")], M[macro("mcnemarC")], M[macro("mcnemarP")] = str(b), str(cc), f"{pm:.3f}"
    for _, r in res.iterrows():
        key = f"{r.metric}{r.contrast}"
        M[macro(key + "Diff")] = f"{100*r.median_diff:+.1f}"
        M[macro(key + "PHolm")] = f"{r.p_holm:.3f}"
    (out / "macros.tex").write_text("% AUTO-GENERATED by src/analyze.py -- do not edit\n" + "".join(
        f"\\def\\{k}{{{v}}}\n" for k, v in M.items()))

    # ---- LaTeX tables
    L = ["% AUTO-GENERATED", "\\begin{table}[t]\\centering\\caption{Median quality metrics by condition (n=%d units).}\\label{tab:desc}" % desc.loc["T", "n"],
         "\\begin{tabular}{lcccc}\\hline Condition & Line cov. & Branch cov. & Mut. score & Bugs found\\\\\\hline"]
    for cnd in COND:
        r = desc.loc[cnd]
        bugs = "n/a" if cnd == "B1" else f"{int(r.bug_detected)}/{int(r.n)}"
        L.append(f"{LABEL[cnd]} & {100*r.cov_line:.1f}\\% & {100*r.cov_branch:.1f}\\% & {100*r.mutation_score:.1f}\\% & {bugs}\\\\")
    L += ["\\hline\\end{tabular}\\end{table}", "",
          "\\begin{table}[t]\\centering\\caption{Paired tests (Holm-corrected). Diff = median paired difference in percentage points; rbc = rank-biserial effect size.}\\label{tab:stats}",
          "\\begin{tabular}{llcccc}\\hline Metric & Contrast & Median diff [95\\% CI] & rbc & $p_{raw}$ & $p_{Holm}$\\\\\\hline"]
    for _, r in res.iterrows():
        if r.test == "Wilcoxon":
            L.append(f"{r.metric.replace('_',' ')} & {r.contrast} & {100*r.median_diff:+.1f} [{100*r.ci_lo:+.1f}, {100*r.ci_hi:+.1f}] & {r.effect_rbc:+.2f} & {r.p_raw:.3f} & {r.p_holm:.3f}\\\\")
        else:
            L.append(f"bug detection & {r.contrast} & T-only {b}, B2-only {cc} & -- & {r.p_raw:.3f} & {r.p_holm:.3f}\\\\")
    L += ["\\hline\\end{tabular}\\end{table}"]
    (out / "tables.tex").write_text("\n".join(L))

    # ---- figures (fixed file names: the slides/paper reference these)
    fig = out / "figures"; col = {"B1": "#8c8c8c", "B2": "#e08a1e", "T": "#2c6fbb"}
    def stamp(ax):
        if synthetic:
            ax.text(.5, .5, "SYNTHETIC TEST DATA", transform=ax.transAxes, ha="center", va="center", rotation=25, alpha=.25, fontsize=22, color="red")
    fig1, axs = plt.subplots(1, 3, figsize=(11, 3.6))
    for ax, (m_, ttl) in zip(axs, [("cov_line", "Line coverage"), ("mutation_score", "Mutation score")] + [("gap", "Coverage − mutation score")]):
        w = wide(df, "cov_line" if m_ == "gap" else m_)
        if m_ == "gap":
            w = wide(df, "cov_line") - wide(df, "mutation_score")
        for i, cnd in enumerate(COND):
            ax.scatter(np.random.default_rng(1).normal(i, .05, len(w)), w[cnd], color=col[cnd], alpha=.7, s=22)
            ax.hlines(w[cnd].median(), i - .25, i + .25, color="k")
        ax.set_xticks(range(3)); ax.set_xticklabels(COND); ax.set_title(ttl); ax.grid(axis="y", alpha=.3); stamp(ax)
    fig1.tight_layout(); fig1.savefig(fig / "fig_metrics_by_condition.png", dpi=300); fig1.savefig(fig / "fig_metrics_by_condition.pdf"); plt.close(fig1)

    fig2, ax = plt.subplots(figsize=(4.4, 3.4))
    ax.bar(["B2 (group)", "T (LLM)"], [desc.loc["B2", "bug_detected"], desc.loc["T", "bug_detected"]], color=[col["B2"], col["T"]])
    ax.set_ylabel("Units where the real bug was detected"); ax.set_ylim(0, desc.loc["T", "n"]); ax.set_title(f"Bug detection (McNemar p={pm:.3f})"); stamp(ax)
    fig2.tight_layout(); fig2.savefig(fig / "fig_bug_detection.png", dpi=300); fig2.savefig(fig / "fig_bug_detection.pdf"); plt.close(fig2)

    fig3, ax = plt.subplots(figsize=(6, 3.4)); Ts = T.sort_values("time_total")
    ax.bar(Ts.unit, Ts.time_gen / 60, label="generation", color="#2c6fbb"); ax.bar(Ts.unit, Ts.time_repair / 60, bottom=Ts.time_gen / 60, label="manual repair", color="#e08a1e")
    ax.set_ylabel("minutes per unit (mean of k runs)"); ax.tick_params(axis="x", rotation=70, labelsize=7); ax.legend(); stamp(ax)
    fig3.tight_layout(); fig3.savefig(fig / "fig_time_breakdown.png", dpi=300); fig3.savefig(fig / "fig_time_breakdown.pdf"); plt.close(fig3)

    fig4, ax = plt.subplots(figsize=(4.4, 3.4)); ax.hist(T.validity.dropna() * 100, bins=10, color=col["T"])
    ax.set_xlabel("Test validity rate (%) of raw LLM output"); ax.set_ylabel("units"); stamp(ax)
    fig4.tight_layout(); fig4.savefig(fig / "fig_validity.png", dpi=300); fig4.savefig(fig / "fig_validity.pdf"); plt.close(fig4)
    print(res.round(4).to_string(index=False)); print("\nwrote tables.tex, macros.tex, stats_summary.csv, figures/ ->", out)


if __name__ == "__main__":
    main()
