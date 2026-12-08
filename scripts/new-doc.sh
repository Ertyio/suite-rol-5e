#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Create project documents from docs/templates with consistent ids and paths.
#
# Usage:
#   scripts/new-doc.sh story  <slug>
#   scripts/new-doc.sh adr    <slug>
#   scripts/new-doc.sh spec   <slug>              # creates spec.md, plan.md, tasks.md
#   scripts/new-doc.sh report <spec-dir> <task>   # e.g. 003-dice-roller T01
#   scripts/new-doc.sh review <spec-dir> <task>
#   scripts/new-doc.sh handoff <scope>           # docs/handoffs (gitignored), scope = spec-dir, phase or 'general'
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TPL="$ROOT/docs/templates"
TODAY="$(date +%F)"

die() { echo "error: $*" >&2; exit 1; }
check_slug() { [[ "$1" =~ ^[a-z0-9]+(-[a-z0-9]+)*$ ]] || die "slug must be kebab-case: '$1'"; }

# next_number <dir> <glob-prefix-regex> <width>
next_number() {
  local dir="$1" regex="$2" width="$3" max=0 n
  if [[ -d "$dir" ]]; then
    while IFS= read -r name; do
      n="$(sed -E "s/^${regex}([0-9]+).*/\1/" <<<"$name")"
      [[ "$n" =~ ^[0-9]+$ ]] && (( 10#$n > max )) && max=$((10#$n))
    done < <(ls -1 "$dir" | grep -E "^${regex}[0-9]+" || true)
  fi
  printf "%0${width}d" $((max + 1))
}

render() { # render <template> <dest> <sed-expr>...
  local tpl="$1" dest="$2"; shift 2
  [[ -e "$dest" ]] && die "already exists: ${dest#$ROOT/}"
  local args=(-e "s/YYYY-MM-DD/$TODAY/g")
  for e in "$@"; do args+=(-e "$e"); done
  sed "${args[@]}" "$tpl" > "$dest"
  echo "created ${dest#$ROOT/}"
}

kind="${1:-}"; shift || true
case "$kind" in
  story)
    slug="${1:-}"; [[ -n "$slug" ]] || die "missing slug"; check_slug "$slug"
    dir="$ROOT/docs/discussion/stories"; n="$(next_number "$dir" "US-" 3)"
    render "$TPL/story.md" "$dir/US-$n-$slug.md" "s/US-000/US-$n/g"
    ;;
  adr)
    slug="${1:-}"; [[ -n "$slug" ]] || die "missing slug"; check_slug "$slug"
    dir="$ROOT/docs/discussion/adr"; n="$(next_number "$dir" "" 4)"
    render "$TPL/adr.md" "$dir/$n-$slug.md" "s/ADR-0000/ADR-$n/g"
    ;;
  spec)
    slug="${1:-}"; [[ -n "$slug" ]] || die "missing slug"; check_slug "$slug"
    base="$ROOT/specs"
    compgen -G "$base/[0-9][0-9][0-9]-$slug" >/dev/null && die "a spec with slug '$slug' already exists"
    n="$(next_number "$base" "" 3)"; dir="$base/$n-$slug"
    mkdir -p "$dir"
    for f in spec decisions plan tasks; do
      render "$TPL/$f.md" "$dir/$f.md" "s/<slug>/$slug/g" "s/\\b000\\b/$n/g"
    done
    mkdir -p "$ROOT/docs/reports/$n-$slug"
    ;;
  report|review)
    spec="${1:-}" task="${2:-}"
    [[ -n "$spec" && -n "$task" ]] || die "usage: new-doc.sh $kind <spec-dir> <task>"
    [[ -d "$ROOT/specs/$spec" ]] || die "unknown spec dir: specs/$spec"
    [[ "$task" =~ ^(T[0-9]{2}|all)$ ]] || die "task must be T01..T99 or 'all'"
    n="${spec%%-*}"; dir="$ROOT/docs/reports/$spec"; mkdir -p "$dir"
    render "$TPL/$kind.md" "$dir/$TODAY-$task-$kind.md" "s/\"000\"/\"$n\"/" "s/Spec 000/Spec $n/" "s/T00/$task/g"
    ;;
  handoff)
    scope="${1:-}"; [[ -n "$scope" ]] || die "missing scope"; check_slug "$scope"
    # Handoffs always live in the MAIN checkout so parallel worktrees share them.
    main_root="$(dirname "$(git -C "$ROOT" rev-parse --path-format=absolute --git-common-dir)")"
    dir="$main_root/docs/handoffs"; mkdir -p "$dir"
    dest="$dir/$TODAY-$scope.md"; i=2
    while [[ -e "$dest" ]]; do dest="$dir/$TODAY-$scope-$i.md"; i=$((i + 1)); done
    render "$TPL/handoff.md" "$dest" "s/<spec-dir | phase-name | general>/$scope/" "s/— <scope> —/— $scope —/"
    ;;
  *)
    sed -n '2,10p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
