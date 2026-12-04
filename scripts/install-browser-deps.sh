#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Chromium support for the Playwright end-to-end tests.
#
# Usage:
#   scripts/install-browser-deps.sh version   print the pinned Playwright version (CI cache key)
#   scripts/install-browser-deps.sh           install Chromium's system libraries (needs sudo, once per machine)
#
# `scripts/setup.sh` downloads the Chromium binary itself; this script only covers the operating
# system libraries, which need root. It never touches anything else.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

case "${1:-install}" in
  version)
    node -p "require('$ROOT/web/package.json').devDependencies['@playwright/test']"
    ;;
  install)
    cd "$ROOT/web"
    if [[ "$(id -u)" == 0 ]]; then
      npx --no-install playwright install-deps chromium
    else
      sudo env "PATH=$PATH" npx --no-install playwright install-deps chromium
    fi
    ;;
  -h|--help)
    sed -n '3,9p' "$0" | sed 's/^# \{0,1\}//'
    ;;
  *)
    echo "Usage: scripts/install-browser-deps.sh [version|install]" >&2
    exit 2
    ;;
esac
