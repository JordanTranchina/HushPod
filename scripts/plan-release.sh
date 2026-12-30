#!/usr/bin/env bash
# Prints the tag that CI must release for this checkout, or nothing if there is nothing new to release.
#   usage: scripts/plan-release.sh        (needs gh with GH_TOKEN, and the "origin" remote)
# The tag is "v" + versionName from app/build.gradle.kts. If the tag exists, the version is already out.
# For a new version it fails if RELEASE_NOTES.md does not start with that version, or if versionCode is
# not higher than in the newest release, because phones then refuse the update.
set -euo pipefail
cd "$(dirname "$0")/.."

GRADLE_FILE=app/build.gradle.kts
version_code() { sed -nE 's/^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*([0-9]+).*/\1/p' | head -n 1; }

NAME="$(sed -nE 's/^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/p' "$GRADLE_FILE" | head -n 1)"
CODE="$(version_code < "$GRADLE_FILE")"
if [[ ! "$NAME" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.]+)?$ || -z "$CODE" ]]; then
  echo "ERROR: cannot read versionName and versionCode from $GRADLE_FILE" >&2
  exit 1
fi
TAG="v$NAME"

# A failed lookup must stop the run; it must not look like "no such tag".
EXISTING="$(git ls-remote --tags origin "refs/tags/$TAG")"
if [[ -n "$EXISTING" ]]; then
  echo "$TAG already exists; nothing to release." >&2
  exit 0
fi

HEADING="$(grep -m 1 '^# ' RELEASE_NOTES.md || true)"
if [[ "${HEADING##* }" != "$TAG" ]]; then
  echo "ERROR: $TAG is a new version, but the first heading in RELEASE_NOTES.md is '$HEADING'" >&2
  exit 1
fi

LAST="$(gh api 'repos/{owner}/{repo}/releases?per_page=20' --jq 'map(select(.draft | not))[0].tag_name // empty')"
if [[ -n "$LAST" ]]; then
  git fetch --quiet --depth=1 origin "refs/tags/$LAST"
  LAST_CODE="$(git show "FETCH_HEAD:$GRADLE_FILE" | version_code)"
  if [[ -z "$LAST_CODE" || "$CODE" -le "$LAST_CODE" ]]; then
    echo "ERROR: versionCode $CODE must be higher than ${LAST_CODE:-unknown} ($LAST)" >&2
    exit 1
  fi
fi

echo "New version: $TAG (versionCode $CODE)" >&2
echo "$TAG"
