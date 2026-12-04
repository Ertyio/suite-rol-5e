#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Decide whether a commit changes documentation only (spec 002, ADR-0012 point 3).
#
# Usage: scripts/ci-changes.sh [--base <ref>] [--branch <name>] [<commit>]
#   <commit>   commit to classify (default: HEAD)
#   --base     ref of the default branch (default: origin/main); the default branch name is the
#              base without its `origin/` prefix
#   --branch   branch of the commit (default: current branch, empty when detached)
#
# Stdout: exactly one line, `docs-only` or `full`. Stderr: the base compared with and, for `full`,
# the reason (default branch / no changes / no merge base / up to 10 non-documentation paths).
# The whole branch is compared with its merge base with the default branch, never with the previous
# push. Any doubt gives `full`. Exit 0 with a decision, 2 on wrong usage.
set -euo pipefail

# Documentation paths: docs/**, specs/**, *.md at the root, the pull request template.
DOC_REGEX='^(docs/|specs/)|^[^/]+\.md$|^\.github/pull_request_template\.md$'

usage() { sed -n '3,12p' "$0" | sed 's/^# \{0,1\}//'; }

base="origin/main"
branch=""
branch_given=0
commit=""

while (( $# > 0 )); do
  case "$1" in
    -h|--help) usage; exit 0 ;;
    --base|--branch)
      if (( $# < 2 )); then echo "ci-changes: $1 needs a value" >&2; exit 2; fi
      if [[ "$1" == --base ]]; then base="$2"; else branch="$2"; branch_given=1; fi
      shift 2 ;;
    -*) echo "ci-changes: unknown option: $1" >&2; usage >&2; exit 2 ;;
    *)
      if [[ -n "$commit" ]]; then echo "ci-changes: more than one commit" >&2; exit 2; fi
      commit="$1"; shift ;;
  esac
done

commit="${commit:-HEAD}"
if (( ! branch_given )); then branch="$(git symbolic-ref --short -q HEAD || true)"; fi
default_branch="${base#origin/}"

full() { echo "full (reason: $1)" >&2; echo full; exit 0; }

if [[ -n "$branch" && "$branch" == "$default_branch" ]]; then
  full "commit is on the default branch ($default_branch)"
fi

sha="$(git rev-parse --verify --quiet "${commit}^{commit}" 2>/dev/null || true)"
[[ -n "$sha" ]] || full "commit not found: $commit"

merge_base="$(git merge-base "$base" "$sha" 2>/dev/null || true)"
[[ -n "$merge_base" ]] || full "no merge base with $base"
echo "base: $merge_base ($base)" >&2

paths="$(git -c core.quotepath=off diff --name-only --no-renames "$merge_base" "$sha" 2>/dev/null)" \
  || full "diff failed"
[[ -n "$paths" ]] || full "no changes against the base"

# grep exit 1 means no line selected (no non-documentation path); any other failure is doubt.
grep_status=0
other="$(grep -vE "$DOC_REGEX" <<<"$paths")" || grep_status=$?
(( grep_status <= 1 )) || full "grep failed (exit $grep_status)"
if [[ -z "$other" ]]; then
  echo "docs-only (every changed path is documentation)" >&2
  echo docs-only
else
  echo "full (non-documentation paths, up to 10):" >&2
  head -n 10 <<<"$other" | sed 's/^/  /' >&2
  echo full
fi
