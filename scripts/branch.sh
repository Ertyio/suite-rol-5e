#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Create session and task branches, each in its own git worktree.
#
# Usage:
#   scripts/branch.sh session <spec-dir|phase-name>              # spec/003-dice-roller or phase/<name>
#   scripts/branch.sh task <spec-dir|phase-name> <nn-task-slug> [--no-worktree]
#   scripts/branch.sh list                                       # show worktrees
#   scripts/branch.sh remove <branch>                            # remove a merged branch and its worktree
#
# Worktrees live next to the repository: "<repo>-worktrees/<branch with / replaced by ->".
# Why "spec/x" + "task/x/nn": git cannot hold both "spec/x" and "spec/x/nn"
# (a ref cannot be file and directory at once), so sub-branches use another prefix.
set -euo pipefail

die() { echo "error: $*" >&2; exit 1; }
check_slug() { [[ "$1" =~ ^[a-z0-9]+(-[a-z0-9]+)*$ ]] || die "must be kebab-case: '$1'"; }

# Main repository root, even when called from inside a worktree.
COMMON="$(git rev-parse --path-format=absolute --git-common-dir)"
MAIN_ROOT="$(dirname "$COMMON")"
WT_BASE="$(dirname "$MAIN_ROOT")/$(basename "$MAIN_ROOT")-worktrees"
MAIN_BRANCH="main"

git -C "$MAIN_ROOT" rev-parse --verify -q "refs/heads/$MAIN_BRANCH" >/dev/null \
  || die "branch '$MAIN_BRANCH' has no commits yet; make an initial commit first"

parent_of() { [[ "$1" =~ ^[0-9]{3}- ]] && echo "spec/$1" || echo "phase/$1"; }
wt_path()   { echo "$WT_BASE/${1//\//-}"; }

add_worktree() { # add_worktree <branch> <base>
  local path; path="$(wt_path "$1")"
  git -C "$MAIN_ROOT" worktree add -b "$1" "$path" "$2"
  echo "worktree: $path"
}

kind="${1:-}"; shift || true
case "$kind" in
  session)
    name="${1:-}"; [[ -n "$name" ]] || die "missing name"; check_slug "$name"
    add_worktree "$(parent_of "$name")" "$MAIN_BRANCH"
    ;;
  task)
    scope="${1:-}" task="${2:-}" flag="${3:-}"
    [[ -n "$scope" && -n "$task" ]] || die "usage: branch.sh task <spec-dir|phase-name> <nn-task-slug> [--no-worktree]"
    check_slug "$scope"; [[ "$task" =~ ^[0-9]{2}-[a-z0-9-]+$ ]] || die "task must look like 01-domain-model"
    parent="$(parent_of "$scope")"
    git -C "$MAIN_ROOT" show-ref -q --verify "refs/heads/$parent" || die "parent branch $parent does not exist"
    branch="task/$scope/$task"
    if [[ "$flag" == "--no-worktree" ]]; then git switch -c "$branch" "$parent"
    else add_worktree "$branch" "$parent"; fi
    ;;
  list)
    git -C "$MAIN_ROOT" worktree list
    ;;
  remove)
    branch="${1:-}"; [[ -n "$branch" ]] || die "missing branch"
    path="$(wt_path "$branch")"
    [[ -d "$path" ]] && git -C "$MAIN_ROOT" worktree remove "$path"
    git -C "$MAIN_ROOT" branch -d "$branch"   # -d refuses unmerged branches on purpose
    ;;
  *)
    sed -n '2,12p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
