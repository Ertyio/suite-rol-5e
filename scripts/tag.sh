#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Create annotated checkpoint tags for human and AI review.
#
# Usage:
#   scripts/tag.sh <spec-dir|phase-name> <checkpoint> [message]
#   scripts/tag.sh list [<spec-dir|phase-name>]    # one line per tag in checkpoint order: date, tag, subject (no signature)
#
# Tag name: cp/<spec-dir|phase-name>/<checkpoint>   e.g. cp/003-dice-roller/plan-approved
# Review a stage with:  git diff cp/003-dice-roller/plan-approved cp/003-dice-roller/build-done
# Releases use plain semver tags (v0.1.0) and are not created by this script.
set -euo pipefail

CHECKPOINTS="research-done requirements-accepted spec-approved plan-approved build-done review-passed merged"

die() { echo "error: $*" >&2; exit 1; }

case "${1:-}" in
  list)
    # Checkpoint order, not creation date: two tags made in the same second would sort at random.
    for scope in $(git tag -l "cp/${2:+$2/}*" | cut -d/ -f2 | sort -u); do
      for checkpoint in $CHECKPOINTS; do
        git tag -l "cp/$scope/$checkpoint" --format='%(creatordate:short)  %(refname:short)  %(contents:lines=1)'
      done
    done
    exit 0 ;;
  ""|-h|--help)
    sed -n '2,10p' "$0" | sed 's/^# \{0,1\}//'; echo "Checkpoints: $CHECKPOINTS"; exit 1 ;;
esac

scope="$1" checkpoint="${2:-}" message="${3:-}"
[[ "$scope" =~ ^[a-z0-9]+(-[a-z0-9]+)*$ ]] || die "scope must be kebab-case: '$scope'"
[[ " $CHECKPOINTS " == *" $checkpoint "* ]] || die "unknown checkpoint '$checkpoint'. Allowed: $CHECKPOINTS"
[[ -z "$(git status --porcelain)" ]] || die "working tree not clean; commit first so the tag points at what was reviewed"

tag="cp/$scope/$checkpoint"
git rev-parse -q --verify "refs/tags/$tag" >/dev/null && die "tag $tag already exists"
git tag -a "$tag" -m "${message:-$scope: $checkpoint}"
echo "tagged $tag at $(git rev-parse --short HEAD)"
