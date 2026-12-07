# SQA-AI-Evaluation

AI-assisted vs. standard SQA — experiment harness

Implements the study in *"Evaluating Whether AI-Assisted Approaches Improve Software Quality Assurance"*:
paired comparison of **B1** (existing human tests), **B2** (group-written, equal time) and **T** (LLM-generated +
≤10 min manual repair) on Defects4J code units, measured with line/branch coverage (JaCoCo), mutation score (PIT),
real-bug detection, test-validity rate and time; plus semi-structured interviews.

## What is tested vs. not tested
Tested in a sandbox with a JDK + JUnit: `javasrc.py` (test-method parsing/removal), `jbuild.py` (compile, salvage,
JUnit run, prune), `SuiteRunner.java`, `analyze.py` and `kappa.py` (on synthetic data).
**Not run anywhere yet** (needs Docker with network + API key): Defects4J checkout, JaCoCo/PIT invocation, Gemini
calls. Expect a debugging round on your first `select_units` / `measure` run — start with ONE unit.

## Setup
Build the image once from the repository root on each computer (~20–40 min; Defects4J
`init.sh` downloads project repos). Docker containers are local to their Docker host:
each group member on a different computer needs to start their own container. The bind
mount makes files under `/app/work` persist in that computer's repository `work/` folder.

**Linux/macOS (from a terminal at the repository root):**
```bash
docker build -t sqa-ai-evaluation .
export GEMINI_API_KEY=...                # never commit it
docker run -it --rm -e GEMINI_API_KEY -v "$PWD":/app sqa-ai-evaluation
```

**Windows PowerShell (from the repository root):**
```powershell
docker build -t sqa-ai-evaluation .
$env:GEMINI_API_KEY = "..."              # never commit it
docker run -it --rm -e GEMINI_API_KEY --mount "type=bind,source=$((Get-Location).Path),target=/app" sqa-ai-evaluation
```

The `docker run` command opens a shell in the new container. To reconnect from another
terminal on the same computer, list its running containers and execute a shell in the
desired one:
```bash
docker ps
docker exec -it <container-id> bash
cd /app
```
`docker ps` and `docker exec` only show and access containers on the current Docker host.
Share or sync the resulting `work/` files with the rest of the group as needed.

Verify the pinned versions in the Dockerfile `ARG`s and `config.yaml` (`llm.model`) exist before building.

## Workflow
The current fixed sample contains 16 units: `Cli-35`, `Codec-6`, `Codec-10`, `Codec-11`, `Codec-15`, `Codec-17`, `Csv-1`, `Csv-3`, `Csv-5`, `Csv-9`, `Csv-11`, `Jsoup-77`, `Jsoup-82`, `Jsoup-84`, `Jsoup-89`, and `Jsoup-93`.

| # | Step | Command | Who |
|---|------|---------|-----|
| 1 | Confirm the 16 selected units | `data/units.json` | setup |
| 2 | Pilot ONE unit end-to-end first | `python -m src.gen_llm_tests --unit Csv-5` | auto |
| 3 | Generate T suites (k=2/unit) | `python -m src.gen_llm_tests` | auto (API key) |
| 4 | Raw validity (TVR) | `python -m src.session validate-raw <unit> <k>` | auto |
| 5 | Manual repair, 10-min clock | `repair-start` → edit → `repair-finish` (`python -m src.session ...`) | **human** |
| 6 | B2 tests (budget = mean T time) | `b2-start <unit>` → write tests → `b2-finish <unit>` | **human**, fixed source only |
| 7 | Measure all suites | `python -m src.measure --all` | auto (hours; PIT) |
| 8 | Aggregate + statistics | `python -m src.aggregate && python -m src.analyze` | auto |
| 9 | Interviews + coding | `interviews/` ; `python interviews/kappa.py coderA.csv coderB.csv` | **human** |

`analyze` writes `results/tables.tex`, `results/macros.tex` (numbers used by the paper via `\input`) and
`results/figures/fig_*.png|pdf` (the slide placeholders use the same names).

## Design decisions the paper must state (they go beyond the current Sec. III–IV)
1. **Unit filter:** exactly one modified class; ≤ `max_class_loc` non-blank lines; an existing green test class whose
   name contains the class name (B1 scope); B1 compiles after trigger-test removal.
2. **B1** = those test classes with bug-triggering methods neutralised (`@Ignore` + rename). B1 can't detect the bug by construction.
3. **Mutant set M_u** = all PIT mutants (default mutators) on the fixed class minus `NON_VIABLE`; killed = `KILLED/TIMED_OUT/MEMORY_ERROR`.
   Same M_u for all conditions (`mutant_status` is stored per run so you can verify).
4. **Bug detection** = ≥1 test passes on fixed and fails on buggy; linkage errors (NoSuchMethodError, …) don't count.
   T's binary value = majority of k runs (≥2 of 3); raw fraction kept in `bug_frac` (sensitivity analysis).
5. **TVR** is computed on the raw LLM output *before* human repair (compile failures dropped method-by-method, then run on fixed).
6. **Repair rule:** >10 min ⇒ human edits discarded, raw suite auto-pruned. After repair, any still-failing test is auto-removed.
7. **B2 budget** = mean over the k runs of (T_gen + T_repair). B2 authors see only the fixed class, no AI tools.
8. Code-unit coverage/mutation are measured on the unit class (and its inner classes) only.

## Known risks (put in Threats to Validity)
- **Data contamination:** Defects4J is public and probably in the LLM's training data.
- **Thinking tokens:** Gemini may count reasoning tokens toward `max_output_tokens` (4096) → truncated outputs.
  `any_truncated` flags this; check in the pilot and raise the limit if needed (and update the paper).
- n = 16 units ⇒ low statistical power; report effect sizes/CIs, not only p-values.
- B2 authors are also the paper authors (not blinded); different human skill level than project developers.
- Human subjects: obtain IRB approval/exemption **before** interviews.
