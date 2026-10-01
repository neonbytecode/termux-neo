#!/usr/bin/env bash
set -euo pipefail

# Read-only upstream divergence report. This script never fetches, merges, or changes the worktree.
remote="${1:-upstream}"
branch="${2:-master}"
ref="${remote}/${branch}"

if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  echo "Run this script inside the Termux Neo repository." >&2
  exit 2
fi

if ! git show-ref --verify --quiet "refs/remotes/${ref}"; then
  echo "Missing ${ref}. Add/fetch the upstream remote before auditing." >&2
  exit 3
fi

merge_base="$(git merge-base HEAD "${ref}")"
read -r behind ahead < <(git rev-list --left-right --count "${ref}...HEAD")

echo "Upstream audit: ${ref}"
echo "Merge base: ${merge_base}"
echo "Ahead: ${ahead}  Behind: ${behind}"
echo
echo "Neo files changed since merge base:"
git diff --name-only "${merge_base}..HEAD"
echo
echo "Likely conflict hotspots (changed on both sides):"
comm -12 \
  <(git diff --name-only "${merge_base}..HEAD" | LC_ALL=C sort) \
  <(git diff --name-only "${merge_base}..${ref}" | LC_ALL=C sort) || true
