#!/usr/bin/env bash
# Prints the notes for a release tag: the files that were added to changes/ since the release before it.
#   usage: scripts/release-notes.sh <tag>        (needs the full history; HEAD is the code to release)
# If no file was added, it lists the titles of the merged pull requests.
set -euo pipefail
cd "$(dirname "$0")/.."
TAG="${1:?usage: scripts/release-notes.sh <tag>}"

PREVIOUS="$({ git tag -l 'v*' | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$' || true; echo "$TAG"; } \
  | sort -Vu | awk -v tag="$TAG" '$0 == tag { print prev; exit } { prev = $0 }')"

echo "# HushPod $TAG"
echo
if [[ -z "$PREVIOUS" ]]; then
  exit 0
fi

FOUND=""
while IFS= read -r file; do
  [[ -f "$file" ]] || continue
  FOUND=1
  sed -e '/^[[:space:]]*$/d' -e '$a\' "$file"
done < <(git -c core.quotePath=false diff --no-renames --name-only --diff-filter=A "$PREVIOUS" HEAD -- 'changes/*.md' ':(exclude)changes/README.md')

if [[ -z "$FOUND" ]]; then
  # A GitHub merge commit has the pull request title in its body.
  git log --first-parent --reverse --format='%s%x09%b%x00' "$PREVIOUS..HEAD" | tr '\n\0' ' \n' \
    | awk -F'\t' '{ sub(/^ +/, "", $1); t = ($1 ~ /^Merge pull request/ && $2 !~ /^ *$/) ? $2 : $1; sub(/ +$/, "", t); if (t != "") print "- " t }'
fi
