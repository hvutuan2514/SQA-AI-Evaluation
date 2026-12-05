#!/usr/bin/env bash
U="$1"; R="$2"
[ -z "$U" ] || [ -z "$R" ] && { echo "usage: ./repair.sh <unit> <run>"; exit 1; }
python3 -m src.session repair-start "$U" "$R" || exit 1
F=$(python3 -c "import json;print(json.load(open('work/$U/T_run$R/session.json'))['file'])")
while true; do
  python3 -m src.check "$U" "$R"
  read -r -p "Press Enter to edit the file in nano, or type y if you are finished: " a
  a=$(printf '%s' "$a" | tr -cd 'a-zA-Z' | tr 'A-Z' 'a-z')
  [ "$a" = "y" ] && break
  nano "$F"
done
python3 -m src.session repair-finish "$U" "$R"
