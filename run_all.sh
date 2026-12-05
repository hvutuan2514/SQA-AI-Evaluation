#!/usr/bin/env bash
# Automated parts of the pipeline. Human steps (repair, B2, interviews) are marked HUMAN.
set -euo pipefail
python3 -m src.select_units                       # 1. sample + filter units (writes data/units.json)
python3 -m src.gen_llm_tests                      # 2. LLM generation, k runs per unit (needs GEMINI_API_KEY)
for u in $(python3 -c "import json;print(' '.join(x['id'] for x in json.load(open('data/units.json'))))"); do
  for k in 1 2 3; do python3 -m src.session validate-raw "$u" "$k"; done   # raw validity rate (TVR)
done
echo "HUMAN: for each unit/run:  python3 -m src.session repair-start <unit> <k>  ...edit...  repair-finish <unit> <k>"
echo "HUMAN: then for each unit:  python3 -m src.session b2-start <unit>  ...write tests...  b2-finish <unit>"
echo "Then:  python3 -m src.measure --all && python3 -m src.aggregate && python3 -m src.analyze"
pip3 freeze > results/environment_freeze.txt
