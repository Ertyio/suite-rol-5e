// SPDX-License-Identifier: AGPL-3.0-or-later
// PostToolUse formatter (FR-017). After an Edit/Write/MultiEdit it formats the edited file:
//   web/** files Prettier supports -> web/node_modules/.bin/prettier --write <file>
//   *.kt / *.kts                   -> Gradle `:<module>:ktlintFormat` (the module of the file)
// It never blocks: any failure, timeout or missing tool prints a warning on stderr and exits 0.
// Budget: 10 s per edit. Gradle on a cold daemon can exceed it: the client is cut off (the daemon
// keeps warming up in the background) and the next edit is fast.
import { execFileSync, spawnSync } from "node:child_process";
import { existsSync, realpathSync } from "node:fs";
import { dirname, isAbsolute, relative, resolve, sep } from "node:path";
import { fileURLToPath } from "node:url";

const BUDGET_MS = 10_000;
const TOOLS = new Set(["Edit", "Write", "MultiEdit"]);
const PRETTIER_EXT = /\.(ts|tsx|js|jsx|mjs|cjs|json|css|html|md|yml|yaml)$/;

const warn = (msg) => process.stderr.write(`format hook: ${msg}\n`);

function run(cmd, args, cwd) {
  const r = spawnSync(cmd, args, { cwd, encoding: "utf8", timeout: BUDGET_MS });
  if (r.error?.code === "ETIMEDOUT") warn(`${cmd} exceeded ${BUDGET_MS / 1000} s, file left as written`);
  else if (r.error) warn(`${cmd} could not run (${r.error.message})`);
  else if (r.status !== 0) warn(`${cmd} failed:\n${(r.stderr || r.stdout).trim().split("\n").slice(-10).join("\n")}`);
}

export function gradleModule(root, file) {
  for (let dir = dirname(file); dir !== root && dir.startsWith(root + sep); dir = dirname(dir)) {
    if (existsSync(resolve(dir, "build.gradle.kts"))) return relative(root, dir).split(sep).join(":");
  }
  return null;
}

// Root = git work tree of the edited file (works in worktrees), not $CLAUDE_PROJECT_DIR.
export function resolveTarget(payload) {
  const target = payload.tool_input?.file_path;
  if (!TOOLS.has(payload.tool_name) || typeof target !== "string") return null;
  try {
    const file = realpathSync(isAbsolute(target) ? target : resolve(payload.cwd ?? process.cwd(), target));
    const top = execFileSync("git", ["rev-parse", "--show-toplevel"], {
      cwd: dirname(file),
      encoding: "utf8",
      stdio: ["ignore", "pipe", "ignore"],
    }).trim();
    const root = realpathSync(top);
    if (!file.startsWith(root + sep)) return null;
    const rel = relative(root, file).split(sep).join("/");
    if (/(^|\/)(node_modules|build|dist|generated)\//.test(rel)) return null;
    return { root, file, rel };
  } catch {
    return null; // vanished file or not in a git work tree
  }
}

async function main() {
  let raw = "";
  for await (const chunk of process.stdin) raw += chunk;
  let payload;
  try {
    payload = JSON.parse(raw);
  } catch {
    return;
  }
  const t = resolveTarget(payload);
  if (!t) return;
  const { root, file, rel } = t;
  if (rel.startsWith("web/") && PRETTIER_EXT.test(rel)) {
    const prettier = resolve(root, "web/node_modules/.bin/prettier");
    if (existsSync(prettier)) run(prettier, ["--write", "--ignore-unknown", file], resolve(root, "web"));
  } else if (/\.kts?$/.test(rel) && !rel.startsWith("build-logic/")) {
    const module = gradleModule(root, file);
    if (module && existsSync(resolve(root, "gradlew"))) {
      run(resolve(root, "gradlew"), ["--console=plain", "-q", `:${module}:ktlintFormat`], root);
    }
  }
}

if (process.argv[1] && realpathSync(process.argv[1]) === fileURLToPath(import.meta.url)) await main();
