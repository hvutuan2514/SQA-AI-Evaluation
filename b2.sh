#!/usr/bin/env bash
U="$1"
[ -z "$U" ] && { echo "usage: ./b2.sh <unit>"; exit 1; }
python3 -m src.session b2-start "$U" || exit 1
F=$(python3 -c "import json;print(json.load(open('work/$U/B2/session.json'))['file'])")
while true; do
  python3 -m src.check "$U" B2
  read -r -p "Press Enter to edit your tests in nano, or type y if you are finished: " a
  a=$(printf '%s' "$a" | tr -cd 'a-zA-Z' | tr 'A-Z' 'a-z')
  [ "$a" = "y" ] && break
  nano "$F"
done
python3 -m src.session b2-finish "$U"
