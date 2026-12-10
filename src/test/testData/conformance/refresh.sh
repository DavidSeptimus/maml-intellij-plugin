#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
  echo "usage: $0 <commit>" >&2
  exit 2
fi
dir=$(cd "$(dirname "$0")" && pwd)
commit=$(gh api "repos/maml-dev/maml.js/commits/$1" --jq .sha)
files=(parse.test.txt error.test.txt)
trap 'for file in "${files[@]}"; do rm -f "$dir/$file.tmp"; done' EXIT

for file in "${files[@]}"; do
  gh api -H "Accept: application/vnd.github.raw" "repos/maml-dev/maml.js/contents/test/$file?ref=$commit" > "$dir/$file.tmp"
done
for file in "${files[@]}"; do
  mv "$dir/$file.tmp" "$dir/$file"
done

echo "Fetched maml-dev/maml.js test files at $commit."
echo "Set that commit in README.md, then run ./gradlew test --tests '*MamlConformanceTest*'."
