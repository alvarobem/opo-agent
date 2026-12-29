#!/usr/bin/env bash
# Runs the questions in abstention-questions.tsv against the REAL model through the console chat,
# then compares each outcome (CITED / ABSTAINED / REJECTED) with the expected one.
#
# Runs on the real corpus: the database must have the norms ingested, indexed and embedded (see AGENTS.md, Commands).
# Costs a few model calls and needs ANTHROPIC_API_KEY in .env. Run it by hand; it is not part of
# ./mvnw verify (no real LLM in CI).
#
#   scripts/abstention-eval.sh                 run the app once with all questions
#   QUESTIONS=scripts/trap-questions.tsv scripts/abstention-eval.sh   use another question file
#   scripts/abstention-eval.sh --from <file>   classify a raw output saved by a previous run
set -euo pipefail

cd "$(dirname "$0")/.."
QUESTIONS="${QUESTIONS:-scripts/abstention-questions.tsv}"
RAW="target/$(basename "$QUESTIONS" .tsv).out"

if [[ "${1:-}" == "--from" ]]; then
  RAW="${2:?usage: --from <raw output file>}"
else
  mkdir -p target
  # one question per stdin line; the chat ends at EOF. Logs off so stdout holds only the answers.
  grep -v '^#' "$QUESTIONS" | cut -f4 | ./mvnw -q spring-boot:run \
    -Dspring-boot.run.arguments="--opo.chat.console.enabled=true --logging.level.root=OFF --spring.main.banner-mode=off" \
    > "$RAW"
  echo "raw output saved in $RAW"
fi

# Each answer starts on a line beginning with the "> " prompt. Classify every block, one per line.
# The JVM may print its own "WARNING:" lines on stdout in the middle of a block (the first vector search loads the
# ONNX runtime): they are not part of the answer, so they are dropped before classifying.
# (No mapfile and no process substitution: macOS ships bash 3.2 and `sh` rejects `< <(...)`.)
CLASSES="$(mktemp)"
EXPECTED="$(mktemp)"
trap 'rm -f "$CLASSES" "$EXPECTED"' EXIT

sed -e 's/^> WARNING:.*$/> /' -e '/^WARNING:/d' "$RAW" | awk '
  function flush() { if (n > 0 && block != "") print kind(block); block = ""; n = 0 }
  function kind(b) {
    if (b ~ /Fuentes:/) return "CITED"
    if (b ~ /^no lo sé$/) return "ABSTAINED"
    return "REJECTED"
  }
  /^> / { flush(); n = 1; block = substr($0, 3); next }
  n > 0 { gsub(/^[ \t]+|[ \t]+$/, ""); if ($0 != "") block = (block == "" ? $0 : block "\n" $0) }
  END { flush() }
' > "$CLASSES"

grep -v '^#' "$QUESTIONS" > "$EXPECTED"

TAB="$(printf '\t')"
pass=0; total=0
printf '%-3s %-10s %-10s %-4s %s\n' ID EXPECTED ACTUAL OK QUESTION
while IFS="$TAB" read -r id expected source question; do
  total=$((total + 1))
  actual="$(sed -n "${total}p" "$CLASSES")"
  [ -n "$actual" ] || actual="MISSING"
  ok="no"
  if [ "$actual" = "$expected" ]; then ok="yes"; pass=$((pass + 1)); fi
  printf '%-3s %-10s %-10s %-4s %s  [%s]\n' "$id" "$expected" "$actual" "$ok" "$question" "$source"
done < "$EXPECTED"

echo
echo "$pass/$total as expected"
[ "$pass" -eq "$total" ]
