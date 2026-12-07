#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Create session and task branches, each in its own git worktree.
#
# Usage:
#   scripts/branch.sh session <spec-dir|phase-name>              # spec/003-dice-roller or phase/<name>
#   scripts/branch.sh task <spec-dir|phase-name> <nn-task-slug> [--no-worktree]
#   scripts/branch.sh list                                       # show worktrees
#   scripts/branch.sh remove <branch>                            # remove a merged branch and its worktree
#   scripts/branch.sh pr <spec-dir|phase-name>                   # push the session branch, open a draft PR to main
#
# `remove` checks that task/<scope>/* is merged into its session branch (spec/<scope> or
# phase/<scope>) and that a session branch is merged into main; unmerged branches are refused.
# `pr` fills .github/pull_request_template.md (spec, checkpoint tags, reports, review); if an open
# PR for the branch already exists it only prints its URL (needs `gh`, ADR-0014).
#
# Worktrees live next to the repository: "<repo>-worktrees/<branch with / replaced by ->". A new worktree gets
# `npm ci` in web/ (skip with BRANCH_SKIP_DEPS=1; without npm it only warns).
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

# A new worktree has no web/node_modules; agents used to find out when a test level failed. Install them here,
# unless BRANCH_SKIP_DEPS=1. Without npm (nvm not loaded) it only warns: the branch is still usable.
install_web_deps() { # install_web_deps <worktree path>
  [[ "${BRANCH_SKIP_DEPS:-0}" == "1" || ! -f "$1/web/package-lock.json" ]] && return 0
  local want; want="$(tr -d 'v \r\n' < "$1/.nvmrc" 2>/dev/null)"; want="${want%%.*}"
  # The Node of .nvmrc, not any npm on PATH (under WSL that may be the Windows one).
  node_matches() { local v; v="$(node --version 2>/dev/null)"; v="${v#v}"; [[ -n "$v" && "${v%%.*}" == "$want" ]]; }
  if ! node_matches && [[ -s "${NVM_DIR:-$HOME/.nvm}/nvm.sh" ]]; then
    # nvm is not written for `set -u`; it changes PATH only in this shell, so no subshell here.
    set +u
    # shellcheck disable=SC1091
    source "${NVM_DIR:-$HOME/.nvm}/nvm.sh" >/dev/null 2>&1 \
      && nvm use --silent "$(tr -d ' \r\n' < "$1/.nvmrc" 2>/dev/null)" >/dev/null 2>&1 || true
    set -u
  fi
  if ! node_matches || ! command -v npm >/dev/null 2>&1; then
    echo "warning: no Node $want with npm found (load nvm); run 'npm ci' in $1/web before the web test levels" >&2
    return 0
  fi
  echo "installing web dependencies (npm ci)…"
  npm --prefix "$1/web" ci --no-audit --no-fund --loglevel=error >/dev/null \
    || echo "warning: npm ci failed in $1/web; run it by hand before the web test levels" >&2
}

add_worktree() { # add_worktree <branch> <base>
  local path; path="$(wt_path "$1")"
  git -C "$MAIN_ROOT" worktree add -b "$1" "$path" "$2"
  install_web_deps "$path"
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
    git -C "$MAIN_ROOT" show-ref -q --verify "refs/heads/$branch" || die "branch '$branch' does not exist"
    if [[ "$branch" =~ ^task/([a-z0-9-]+)/[^/]+$ ]]; then
      # A task branch is integrated into its session branch, never into main.
      scope="${BASH_REMATCH[1]}"; target=""
      for candidate in "$(parent_of "$scope")" "spec/$scope" "phase/$scope"; do
        if git -C "$MAIN_ROOT" show-ref -q --verify "refs/heads/$candidate"; then target="$candidate"; break; fi
      done
      [[ -n "$target" ]] || die "no session branch (spec/$scope or phase/$scope) to check '$branch' against"
    else
      target="$MAIN_BRANCH"
    fi
    git -C "$MAIN_ROOT" merge-base --is-ancestor "$branch" "$target" \
      || die "'$branch' is not merged into '$target'; nothing was removed"
    path="$(wt_path "$branch")"
    if [[ -d "$path" ]]; then git -C "$MAIN_ROOT" worktree remove "$path"; fi
    git -C "$MAIN_ROOT" branch -D "$branch" # merged into $target (checked above); -d would test against HEAD
    ;;
  pr)
    name="${1:-}"; [[ -n "$name" ]] || die "missing name"; check_slug "$name"
    command -v gh >/dev/null 2>&1 || die "gh (GitHub CLI) is required and must be authenticated (ADR-0014)"
    branch="$(parent_of "$name")"
    git -C "$MAIN_ROOT" show-ref -q --verify "refs/heads/$branch" || die "branch $branch does not exist"
    existing="$(gh pr list --head "$branch" --base "$MAIN_BRANCH" --state open --json url --jq '.[0].url // empty')"
    if [[ -n "$existing" ]]; then echo "$existing"; exit 0; fi

    body="$(git -C "$MAIN_ROOT" show "$branch:.github/pull_request_template.md" 2>/dev/null)" \
      || die ".github/pull_request_template.md does not exist in $branch"

    # Spec section
    if [[ "$branch" == spec/* ]]; then
      title="Spec ${name%%-*}: ${name#*-}"; title="${title//-/ }"
      spec_text="- Spec: [\`specs/$name/spec.md\`](../blob/$branch/specs/$name/spec.md)
- Plan: [\`specs/$name/plan.md\`](../blob/$branch/specs/$name/plan.md)
- Tasks: [\`specs/$name/tasks.md\`](../blob/$branch/specs/$name/tasks.md)"
    else
      title="Phase: ${name//-/ }"
      spec_text="No spec: this is a phase branch (\`$branch\`)."
    fi

    # Checkpoint tags in checkpoint order (tag.sh list): range plus one line per tag.
    mapfile -t tags < <("$(dirname "${BASH_SOURCE[0]}")/tag.sh" list "$name" | awk '{print $2}')
    if (( ${#tags[@]} == 0 )); then tags_text="No checkpoint tags yet."
    else
      tags_text="Range: \`${tags[0]}\` .. \`${tags[${#tags[@]}-1]}\`"$'\n'
      for t in "${tags[@]}"; do tags_text+=$'\n'"- \`$t\`"; done
    fi

    # Reports and reviews committed in the branch.
    reports_text="" reviews_text=""
    while IFS= read -r f; do
      [[ -n "$f" ]] || continue
      line="- [\`$f\`](../blob/$branch/$f)"
      if [[ "$f" == *-review.md ]]; then reviews_text+="$line"$'\n'; else reports_text+="$line"$'\n'; fi
    done < <(git -C "$MAIN_ROOT" ls-tree -r --name-only "$branch" -- "docs/reports/$name/")
    [[ -n "$reports_text" ]] || reports_text="No reports yet."$'\n'
    [[ -n "$reviews_text" ]] || reviews_text="No review yet."$'\n'
    reports_block="**Reports**"$'\n\n'"$reports_text"$'\n'"**Review**"$'\n\n'"$reviews_text"

    body="${body//\{\{SPEC\}\}/$spec_text}"
    body="${body//\{\{TAGS\}\}/$tags_text}"
    body="${body//\{\{REPORTS\}\}/$reports_block}"
    body+=$'\n\n'"🤖 Generated with [Claude Code](https://claude.com/claude-code)"$'\n'

    git -C "$MAIN_ROOT" push -u origin "$branch"
    gh pr create --draft --base "$MAIN_BRANCH" --head "$branch" --title "$title" --body "$body"
    ;;
  *)
    sed -n '2,17p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
