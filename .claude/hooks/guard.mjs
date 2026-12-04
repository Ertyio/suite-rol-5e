// SPDX-License-Identifier: AGPL-3.0-or-later
// PreToolUse guard (FR-017). Reads the hook payload (JSON) from stdin and exits with code 2 and a
// reason on stderr when an edit targets: the root LICENSE, an ADR whose current content has
// `status: accepted`, or a migration that already exists in `main`; and, in a task worktree (branch
// `task/<scope>/<nn>-<slug>`), any file outside the task's "Allowed files" in `specs/<scope>/tasks.md`
// read from the ref `spec/<scope>` (never the work tree copy). Anything else exits 0.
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

// Glob -> RegExp: `*` within a segment, `**` any depth, `{a,b}` alternatives, trailing `/` = whole folder.
function globToRegExp(pattern) {
  let glob = pattern.startsWith("./") ? pattern.slice(2) : pattern;
  if (glob.endsWith("/")) glob += "**";
  let out = "";
  let inGroup = false;
  for (let i = 0; i < glob.length; i++) {
    const c = glob[i];
    if (c === "*" && glob[i + 1] === "*") {
      if (glob[i + 2] === "/") {
        out += "(?:.*/)?";
        i += 2;
      } else {
        out += ".*";
        i += 1;
      }
    } else if (c === "*") out += "[^/]*";
    else if (c === "{") {
      out += "(?:";
      inGroup = true;
    } else if (c === "}" && inGroup) {
      out += ")";
      inGroup = false;
    } else if (c === "," && inGroup) out += "|";
    else out += c.replace(/[.+^$()|[\]\\?{}]/g, "\\$&");
  }
  return new RegExp(`^${out}$`);
}

// Backtick spans of the "Allowed files" item of the `## T<nn>` block, or null when not found.
function allowedPatterns(tasksFile, nn) {
  const lines = tasksFile.split(/\r?\n/);
  const start = lines.findIndex((l) => new RegExp(`^## T${nn}(?!\\d)`).test(l));
  if (start < 0) return null;
  let end = lines.findIndex((l, i) => i > start && /^## /.test(l));
  if (end < 0) end = lines.length;
  const block = lines.slice(start, end);
  const from = block.findIndex((l) => /^- \*\*Allowed files:?\*\*/.test(l));
  if (from < 0) return null;
  let to = block.findIndex((l, i) => i > from && /^- \*\*/.test(l));
  if (to < 0) to = block.length;
  const patterns = [...block.slice(from, to).join("\n").matchAll(/`([^`]+)`/g)].map((m) => m[1]);
  return patterns.length > 0 ? patterns : null;
}

function taskScopeViolation(root, rel) {
  let branch;
  try {
    branch = git(root, ["symbolic-ref", "--short", "-q", "HEAD"]);
  } catch {
    return null; // detached HEAD or no HEAD: unrestricted
  }
  const m = /^task\/([^/]+)\/(\d+)-[^/]+$/.exec(branch);
  if (!m) return null; // main checkout, session branches, anything else: unrestricted
  const [, scope, nn] = m;
  const task = `T${nn}`;
  if (!/^\d{3}-[^/]+$/.test(scope)) {
    return `branch ${branch} is a task branch of a phase scope: no tasks file defines its allowed files. Ask the orchestrator.`;
  }
  const tasksPath = `specs/${scope}/tasks.md`;
  let tasksFile;
  try {
    tasksFile = execFileSync("git", ["show", `spec/${scope}:${tasksPath}`], {
      cwd: root,
      encoding: "utf8",
      stdio: ["ignore", "pipe", "ignore"],
    });
  } catch {
    return `branch ${branch}: cannot read ${tasksPath} from the ref spec/${scope}, so the allowed files of ${task} are unknown.`;
  }
  const patterns = allowedPatterns(tasksFile, nn);
  if (!patterns) {
    return `branch ${branch}: ${tasksPath} (spec/${scope}) has no "${task}" block with an "Allowed files" item.`;
  }
  if (new RegExp(`^docs/reports/${scope}/[^/]*-${task}-report\\.md$`).test(rel)) return null;
  if (patterns.some((p) => globToRegExp(p).test(rel))) return null;
  return `${rel} is outside the allowed files of task ${task} (${scope}). Allowed: ${patterns.join(", ")}, docs/reports/${scope}/*-${task}-report.md. Report it instead of editing it.`;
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
  return taskScopeViolation(root, rel);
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
