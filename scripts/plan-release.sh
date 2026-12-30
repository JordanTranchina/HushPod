#!/usr/bin/env bash
# Prints the tag that CI must release for this checkout, or nothing if there is nothing new to release.
#   usage: scripts/plan-release.sh        (needs the full history and the "origin" remote)
# No version number is stored in the code. The next one is the highest vX.Y.Z tag with the last part
# plus one, so the order of merges cannot give two changes the same number. hushpod.versionSeries in
# gradle.properties sets X.Y; the first release of a new series is X.Y.0.
# Only a change that goes into the app makes a release, not a change to tests, documents or CI.
set -euo pipefail
cd "$(dirname "$0")/.."

SERIES="$(sed -nE 's/^[[:space:]]*hushpod\.versionSeries[[:space:]]*=[[:space:]]*([0-9]+\.[0-9]+)[[:space:]]*$/\1/p' gradle.properties | tail -n 1)"
if [[ -z "$SERIES" ]]; then
  echo "ERROR: hushpod.versionSeries in gradle.properties must be X.Y" >&2
  exit 1
fi

git fetch --quiet --tags origin
LAST="$(git tag -l 'v*' | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$' | sort -V | tail -n 1 || true)"
if [[ -z "$LAST" ]]; then
  echo "ERROR: no vX.Y.Z tag found; is this a shallow clone?" >&2
  exit 1
fi

if [[ "$LAST" == "v$SERIES."* ]]; then
  TAG="v$SERIES.$(( ${LAST##*.} + 1 ))"
else
  TAG="v$SERIES.0"
  if [[ "$(printf '%s\n' "$LAST" "$TAG" | sort -V | tail -n 1)" != "$TAG" ]]; then
    echo "ERROR: hushpod.versionSeries=$SERIES is lower than the last release $LAST" >&2
    exit 1
  fi
fi

# An old run that starts again must not release code that is older than the last release.
if ! git merge-base --is-ancestor "$LAST" HEAD; then
  echo "This checkout does not contain $LAST; nothing to release." >&2
  exit 0
fi

if git diff --quiet "$LAST" HEAD -- app core gradle gradle.properties build.gradle.kts settings.gradle.kts \
  ':(exclude,glob)**/src/test/**' ':(exclude,glob)**/src/androidTest/**'; then
  echo "No change to the app since $LAST; nothing to release." >&2
  exit 0
fi

echo "Next release: $TAG (last: $LAST)" >&2
echo "$TAG"
