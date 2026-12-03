// SPDX-License-Identifier: AGPL-3.0-or-later
// PreToolUse guard (FR-017). Reads the hook payload (JSON) from stdin and exits with code 2 and a
// reason on stderr when an edit targets: the root LICENSE, an ADR whose current content has
// `status: accepted`, or a migration that already exists in `main`. Anything else exits 0.
// Limit: it only sees Edit/Write/MultiEdit/NotebookEdit; shell commands (sed -i, tee, ...) are not parsed.
import { execFileSync } from "node:child_process";
import { existsSync, readFileSync, realpathSync } from "node:fs";
import { dirname, isAbsolute, relative, resolve } from "node:path";

const EDIT_TOOLS = new Set(["Edit", "Write", "MultiEdit", "NotebookEdit"]);

function git(cwd, args) {
  return execFileSync("git", args, { cwd, encoding: "utf8", stdio: ["ignore", "pipe", "ignore"] }).trim();
}

function nearestExistingDir(path) {
  let dir = dirname(path);
  while (!existsSync(dir) && dirname(dir) !== dir) dir = dirname(dir);
  return dir;
}

function isAcceptedAdr(file) {
  if (!existsSync(file)) return false;
  const match = /^---\r?\n([\s\S]*?)\r?\n---/.exec(readFileSync(file, "utf8"));
  if (!match) return false;
  return /^status:\s*["']?accepted["']?\s*(#.*)?$/m.test(match[1]);
}

function existsInMain(root, rel) {
  try {
    git(root, ["cat-file", "-e", `main:${rel}`]);
    return true;
  } catch {
    return false;
  }
}

function check(payload) {
  if (!EDIT_TOOLS.has(payload.tool_name)) return null;
  const input = payload.tool_input ?? {};
  const target = input.file_path ?? input.notebook_path;
  if (typeof target !== "string" || target === "") return null;

  const abs = isAbsolute(target) ? resolve(target) : resolve(payload.cwd ?? process.cwd(), target);
  let root;
  let resolved;
  try {
    const dir = nearestExistingDir(abs);
    root = realpathSync(git(dir, ["rev-parse", "--show-toplevel"]));
    resolved = resolve(realpathSync(dir), relative(dir, abs));
  } catch {
    return null; // not inside a git work tree: nothing to protect
  }
  const rel = relative(root, resolved).split("\\").join("/");
  if (rel.startsWith("../")) return null;

  if (rel === "LICENSE") {
    return "LICENSE must not be modified (ADR-0008, CLAUDE.md). Ask the owner.";
  }
  if (/^docs\/discussion\/adr\/[^/]+\.md$/.test(rel) && isAcceptedAdr(resolved)) {
    return `${rel} has status: accepted and is binding (ADR-0011). A changed decision needs a new ADR; an amendment needs the owner.`;
  }
  if (/(^|\/)migrations\/[^/]+\.(sqm|sql)$/.test(rel) && existsInMain(root, rel)) {
    return `${rel} already exists in main: published migrations are never edited (ADR-0010). Add a new migration.`;
  }
  return null;
}

{
  let raw = "";
  for await (const chunk of process.stdin) raw += chunk;
  let payload;
  try {
    payload = JSON.parse(raw);
  } catch {
    process.exit(0); // never block on a payload we cannot read
  }
  const reason = check(payload);
  if (reason) {
    process.stderr.write(`Blocked by .claude/hooks/guard.mjs: ${reason}\n`);
    process.exit(2);
  }
}
