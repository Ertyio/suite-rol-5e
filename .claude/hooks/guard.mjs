// SPDX-License-Identifier: AGPL-3.0-or-later
// PreToolUse guard (FR-017). Reads the hook payload (JSON) from stdin and exits with code 2 and a
// reason on stderr when an edit targets: the root LICENSE, an ADR whose current content has
// `status: accepted`, or a migration that already exists in `main`; and, in a task worktree (branch
// `task/<scope>/<nn>-<slug>`), any file outside the task's "Allowed files" in `specs/<scope>/tasks.md`
// read from the ref `spec/<scope>` (never the work tree copy). Anything else exits 0.
// Bash commands are parsed for the usual file writes (redirections, tee, sed -i, perl -i, cp, mv) and each
// target gets the same rules. Limit: a best-effort parser; paths built from variables, globs or `~` are not
// resolved, and writes made by other programs (python, git, gradle, ...) are not seen.
import { execFileSync } from "node:child_process";
import { existsSync, readFileSync, realpathSync, statSync } from "node:fs";
import { basename, dirname, isAbsolute, join, relative, resolve } from "node:path";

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

// Words ({ word, dynamic }) and operators ({ op }) of a shell command, quotes removed and heredoc bodies
// skipped. `dynamic` marks a word whose value depends on expansion ($, `, globs, ~): it cannot be resolved.
function shellTokens(command) {
  const tokens = [];
  const heredocs = [];
  let word = null;
  let dynamic = false;
  let heredocNext = null;
  const push = () => {
    if (word === null) return;
    tokens.push({ word, dynamic });
    if (heredocNext !== null) heredocs.push({ delim: word, strip: heredocNext });
    heredocNext = null;
    word = null;
    dynamic = false;
  };
  let i = 0;
  while (i < command.length) {
    const c = command[i];
    if (c === "'") {
      const j = command.indexOf("'", i + 1);
      const end = j < 0 ? command.length : j;
      word = (word ?? "") + command.slice(i + 1, end);
      i = end + 1;
    } else if (c === '"') {
      let j = i + 1;
      let text = "";
      while (j < command.length && command[j] !== '"') {
        if (command[j] === "\\" && j + 1 < command.length) {
          text += command[j + 1];
          j += 2;
          continue;
        }
        if (command[j] === "$" || command[j] === "`") dynamic = true;
        text += command[j++];
      }
      word = (word ?? "") + text;
      i = j + 1;
    } else if (c === "\\") {
      if (command[i + 1] !== "\n") word = (word ?? "") + (command[i + 1] ?? "");
      i += 2;
    } else if (c === "#" && word === null) {
      while (i < command.length && command[i] !== "\n") i++;
    } else if (c === "\n") {
      push();
      tokens.push({ op: "\n" });
      i++;
      while (heredocs.length > 0) {
        const { delim, strip } = heredocs.shift();
        while (i < command.length) {
          let end = command.indexOf("\n", i);
          if (end < 0) end = command.length;
          const line = command.slice(i, end);
          i = end + 1;
          if ((strip ? line.replace(/^\t+/, "") : line) === delim) break;
        }
      }
    } else if (/\s/.test(c)) {
      push();
      i++;
    } else {
      const rest = command.slice(i);
      const op =
        (word === null ? /^\d+(?:>>|>\||>&|>)/.exec(rest) : null) ??
        /^(?:&>>|&>|>>|>\||>&|>|<<-|<<<|<<|<&|<|\|\||\||&&|;;|;|&|\(|\))/.exec(rest);
      if (op) {
        push();
        tokens.push({ op: op[0] });
        if (op[0] === "<<" || op[0] === "<<-") heredocNext = op[0] === "<<-";
        i += op[0].length;
      } else {
        if (/[$`*?[~{]/.test(c)) dynamic = true;
        word = (word ?? "") + c;
        i++;
      }
    }
  }
  push();
  return tokens;
}

// Paths that one simple command (its words, without redirections) writes, relative to `dir`.
function commandWrites(args, dir) {
  let k = 0;
  while (k < args.length && /^[A-Za-z_][A-Za-z0-9_]*=/.test(args[k].word)) k++;
  if (k >= args.length || args[k].dynamic) return [];
  const name = basename(args[k].word);
  const rest = args.slice(k + 1);
  const options = rest.filter((a) => a.word.startsWith("-"));
  let positional = rest.filter((a) => !a.word.startsWith("-"));
  let files = [];
  if (name === "tee") {
    files = positional;
  } else if (name === "sed" || name === "perl") {
    if (!options.some((a) => /^-[a-zA-Z]*i/.test(a.word) || a.word.startsWith("--in-place"))) return [];
    const scriptOptions = name === "sed" ? ["-e", "-f", "--expression", "--file"] : ["-e", "-E"];
    let scriptGiven = false;
    positional = [];
    for (let j = 0; j < rest.length; j++) {
      const w = rest[j].word;
      if (scriptOptions.includes(w)) {
        scriptGiven = true;
        j++;
      } else if (/^--(expression|file)=/.test(w) || (name === "perl" && /^-[a-zA-Z]*[eE]$/.test(w))) {
        scriptGiven = true;
        if (name === "perl") j++;
      } else if (!w.startsWith("-")) positional.push(rest[j]);
    }
    files = scriptGiven ? positional : positional.slice(1);
  } else if (name === "cp" || name === "mv") {
    if (positional.length < 2) return [];
    const dest = positional[positional.length - 1];
    if (dest.dynamic) return [];
    const destPath = resolve(dir, dest.word);
    let isDir = false;
    try {
      isDir = statSync(destPath).isDirectory();
    } catch {
      isDir = false;
    }
    if (!isDir) return [destPath];
    return positional
      .slice(0, -1)
      .filter((a) => !a.dynamic)
      .map((a) => join(destPath, basename(a.word)));
  }
  return files.filter((a) => !a.dynamic).map((a) => resolve(dir, a.word));
}

// Absolute paths a Bash command writes, as far as shellTokens/commandWrites can tell. Follows literal `cd`.
function bashWrites(command, cwd) {
  const tokens = shellTokens(command);
  const targets = [];
  let dir = cwd;
  let args = [];
  const flush = () => {
    targets.push(...commandWrites(args, dir));
    if (args.length === 2 && args[0].word === "cd" && !args[1].dynamic) dir = resolve(dir, args[1].word);
    args = [];
  };
  for (let k = 0; k < tokens.length; k++) {
    const t = tokens[k];
    if (t.word !== undefined) {
      args.push(t);
    } else if (/[<>]/.test(t.op)) {
      const next = tokens[k + 1];
      if (next?.word === undefined) continue;
      k++;
      if (t.op.includes(">") && !t.op.endsWith(">&") && !next.dynamic) targets.push(resolve(dir, next.word));
    } else {
      flush();
    }
  }
  flush();
  return targets;
}

function check(payload) {
  const input = payload.tool_input ?? {};
  const cwd = payload.cwd ?? process.cwd();
  if (payload.tool_name === "Bash") {
    if (typeof input.command !== "string") return null;
    for (const target of bashWrites(input.command, cwd)) {
      const reason = checkPath(target);
      if (reason) return `(a write by a Bash command) ${reason}`;
    }
    return null;
  }
  if (!EDIT_TOOLS.has(payload.tool_name)) return null;
  const target = input.file_path ?? input.notebook_path;
  if (typeof target !== "string" || target === "") return null;
  return checkPath(isAbsolute(target) ? resolve(target) : resolve(cwd, target));
}

function checkPath(abs) {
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
