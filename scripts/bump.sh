#!/usr/bin/env bash
# New version: versionName in version.properties, versionCode + 1, a commit and the tag.
#
#   scripts/bump.sh 1.0.1
#   git push && git push origin v1.0.1      # the tag starts .github/workflows/release.yml
set -euo pipefail
cd "$(dirname "$0")/.."

version="${1:?usage: scripts/bump.sh X.Y.Z}"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "version must look like 1.2.3" >&2; exit 1; }
git diff --quiet && git diff --cached --quiet || { echo "commit or stash your changes first" >&2; exit 1; }
git rev-parse -q --verify "refs/tags/v$version" >/dev/null && { echo "tag v$version already exists" >&2; exit 1; }

code=$(sed -n 's/^versionCode=//p' version.properties)
next=$((code + 1))
sed -i.bak -e "s/^versionName=.*/versionName=$version/" -e "s/^versionCode=.*/versionCode=$next/" version.properties
rm -f version.properties.bak

git add version.properties
git commit -q -m "Fazo $version"
git tag "v$version"
echo "versionName=$version versionCode=$next. Now: git push && git push origin v$version"
