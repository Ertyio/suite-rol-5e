#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-or-later
# Development mode (FR-020): the backend on the default port plus the Vite dev server, which
# proxies /api to it. Ctrl+C (or SIGTERM) stops both, including their child processes.
#   Backend:  apps/api/build/install/api/bin/api --port 4815 --data-dir build/dev-data
#   Frontend: http://127.0.0.1:5173 (Vite; fixed port, fails if it is taken)
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT" || exit 2

API_PORT=4815
WEB_PORT=5173
DATA_DIR="$ROOT/build/dev-data"

command -v setsid >/dev/null 2>&1 || { echo "ERROR  setsid not found (util-linux)" >&2; exit 1; }
[[ -d web/node_modules ]] || { echo "ERROR  web/node_modules missing: run scripts/setup.sh first" >&2; exit 1; }

echo "dev: building the backend distribution..."
./gradlew --console=plain -q :apps:api:installDist || { echo "ERROR  installDist failed" >&2; exit 1; }
mkdir -p "$DATA_DIR"

pids=()
stopping=0
stop_all() {
  (( stopping )) && return
  stopping=1
  echo
  echo "dev: stopping..."
  local p
  for p in "${pids[@]}"; do kill -TERM -- "-$p" 2>/dev/null; done
  for _ in {1..50}; do # up to 5 s for a clean exit
    local alive=0
    for p in "${pids[@]}"; do kill -0 -- "-$p" 2>/dev/null && alive=1; done
    (( alive )) || break
    sleep 0.1
  done
  for p in "${pids[@]}"; do kill -KILL -- "-$p" 2>/dev/null; done
}
trap 'stop_all; exit 130' INT
trap 'stop_all; exit 143' TERM
trap 'stop_all' EXIT

# Each child gets its own session/process group so that the whole tree can be signalled.
setsid apps/api/build/install/api/bin/api --port "$API_PORT" --data-dir "$DATA_DIR" &
pids+=("$!")
setsid npm --prefix web run dev -- --host 127.0.0.1 --port "$WEB_PORT" --strictPort &
pids+=("$!")

echo "dev: backend  http://127.0.0.1:$API_PORT"
echo "dev: frontend http://127.0.0.1:$WEB_PORT  (Ctrl+C stops both)"

# Return as soon as either child exits, then stop the other one.
wait -n
echo "dev: a process exited; shutting down" >&2
stop_all
exit 1
