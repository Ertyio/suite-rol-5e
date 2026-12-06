// SPDX-License-Identifier: AGPL-3.0-or-later
// Run with: node --test .claude/hooks/
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { after, test } from "node:test";
import { fileURLToPath } from "node:url";

const guard = join(dirname(fileURLToPath(import.meta.url)), "guard.mjs");
const sh = (cwd, ...args) => {
  const r = spawnSync("git", args, { cwd, encoding: "utf8" });
  assert.equal(r.status, 0, r.stderr);
};

// Scratch repo with a space in its path, a `main` branch and a published migration.
const root = join(mkdtempSync(join(tmpdir(), "guard test ")), "repo");
mkdirSync(root);
sh(root, "init", "-q", "-b", "main");
const files = {
  LICENSE: "licence\n",
  "docs/discussion/adr/0001-a.md": "---\nid: ADR-0001\nstatus: accepted         # proposed | accepted\n---\n# A\n",
  "docs/discussion/adr/0002-b.md": "---\nid: ADR-0002\nstatus: proposed         # proposed | accepted\n---\n# B\n",
  "adapters/x/src/main/sqldelight/migrations/1.sqm": "-- m\n",
};
for (const [name, body] of Object.entries(files)) {
  mkdirSync(dirname(join(root, name)), { recursive: true });
  writeFileSync(join(root, name), body);
}
sh(root, "add", ".");
sh(root, "-c", "user.name=t", "-c", "user.email=t@t", "-c", "commit.gpgsign=false", "commit", "-q", "-m", "init");
sh(root, "checkout", "-q", "-b", "feature");
writeFileSync(join(root, "adapters/x/src/main/sqldelight/migrations/2.sqm"), "-- new\n");
after(() => rmSync(join(root, ".."), { recursive: true, force: true }));

const run = (tool_name, file, key = "file_path", cwd = root) =>
  spawnSync("node", [guard], {
    input: JSON.stringify({ tool_name, cwd, tool_input: { [key]: file } }),
    encoding: "utf8",
  });

const blocked = [
  ["LICENSE (absolute)", "Edit", join(root, "LICENSE")],
  ["LICENSE (relative to cwd)", "Write", "LICENSE"],
  ["accepted ADR", "Edit", "docs/discussion/adr/0001-a.md"],
  ["accepted ADR via MultiEdit", "MultiEdit", join(root, "docs/discussion/adr/0001-a.md")],
  ["migration already in main", "Edit", "adapters/x/src/main/sqldelight/migrations/1.sqm"],
];
for (const [name, tool, file] of blocked) {
  test(`blocks ${name}`, () => {
    const r = run(tool, file);
    assert.equal(r.status, 2);
    assert.match(r.stderr, /Blocked by/);
  });
}

const allowed = [
  ["proposed ADR", "Edit", "docs/discussion/adr/0002-b.md"],
  ["new ADR", "Write", "docs/discussion/adr/0003-c.md"],
  ["new migration (not in main)", "Write", "adapters/x/src/main/sqldelight/migrations/2.sqm"],
  ["source file", "Edit", "src/Main.kt"],
  ["nested LICENSE-named file", "Edit", "web/LICENSE"],
  ["file outside any repo", "Write", "/tmp/guard-test-outside.txt"],
];
for (const [name, tool, file] of allowed) {
  test(`allows ${name}`, () => {
    assert.equal(run(tool, file).status, 0);
  });
}

test("ignores non-edit tools and malformed payloads", () => {
  assert.equal(run("Read", join(root, "LICENSE")).status, 0);
  const r = spawnSync("node", [guard], { input: "not json", encoding: "utf8" });
  assert.equal(r.status, 0);
});

test("NotebookEdit uses notebook_path", () => {
  assert.equal(run("NotebookEdit", join(root, "LICENSE"), "notebook_path").status, 2);
});

// --- task scope rule (FR-017): temporary repository with a session branch and task worktrees -------
const tasksFile = [
  "# Tasks",
  "",
  "## T01 — First",
  "",
  "- **Allowed files:**",
  "  - `web/src/**`, `web/e2e/{a,b}.spec.ts`, `scripts/x.sh`",
  "  - `docs/folder/` and `src/*.kt`",
  "- **Done when:**",
  "  - [ ] `not/allowed/here.txt` is only a mention",
  "",
  "## T02 — Second",
  "",
  "- **Scope:** nothing to list",
  "",
  "## T10 — Tenth",
  "",
  "- **Allowed files:** `ten/**`",
  "",
].join("\n");
const tasksPath = "specs/001-x/tasks.md";
const tRoot = join(mkdtempSync(join(tmpdir(), "guard task ")), "repo");
mkdirSync(tRoot);
const gitc = (cwd, ...args) => sh(cwd, "-c", "user.name=t", "-c", "user.email=t@t", "-c", "commit.gpgsign=false", ...args);
sh(tRoot, "init", "-q", "-b", "main");
mkdirSync(join(tRoot, "specs/001-x"), { recursive: true });
writeFileSync(join(tRoot, "README.md"), "r\n");
writeFileSync(join(tRoot, tasksPath), "# placeholder\n");
sh(tRoot, "add", ".");
gitc(tRoot, "commit", "-q", "-m", "init");
sh(tRoot, "checkout", "-q", "-b", "spec/001-x");
writeFileSync(join(tRoot, tasksPath), tasksFile);
sh(tRoot, "add", ".");
gitc(tRoot, "commit", "-q", "-m", "tasks");
sh(tRoot, "checkout", "-q", "main");
const wtBase = join(tRoot, "..", "wt");
const worktree = (name, branch, from) => {
  sh(tRoot, "worktree", "add", "-q", "-b", branch, join(wtBase, name), from);
  return join(wtBase, name);
};
const task1 = worktree("t1", "task/001-x/01-first", "spec/001-x");
const task2 = worktree("t2", "task/001-x/02-second", "spec/001-x");
const task9 = worktree("t9", "task/001-x/09-missing", "spec/001-x");
const phase = worktree("ph", "task/some-phase/01-x", "spec/001-x");
const session = worktree("se", "spec/001-x-copy", "spec/001-x");
const detached = join(wtBase, "det");
sh(tRoot, "worktree", "add", "-q", "--detach", detached, "spec/001-x");
// A task agent edits its own copy of the tasks file: the rule must ignore it.
writeFileSync(join(task1, tasksPath), tasksFile.replace("`scripts/x.sh`", "`scripts/x.sh`, `sneaky/**`"));
after(() => rmSync(join(tRoot, ".."), { recursive: true, force: true }));

// The process cwd is the main checkout; the rule follows the edited file's work tree.
const runIn = (tree, rel) => run("Edit", join(tree, rel), "file_path", tRoot);
const taskBlocked = [
  ["a path outside the patterns", task1, "other/file.txt"],
  ["a pattern only mentioned in another item", task1, "not/allowed/here.txt"],
  ["a path allowed only by the edited work tree copy of tasks.md", task1, "sneaky/x.txt"],
  ["a nested file under `*` (one segment)", task1, "src/a/b.kt"],
  ["a block without Allowed files", task2, "web/src/a.ts"],
  ["a task whose block does not exist", task9, "web/src/a.ts"],
  ["a task branch of a phase scope", phase, "web/src/a.ts"],
  ["another task's report", task1, "docs/reports/001-x/2026-01-01-T02-report.md"],
];
for (const [name, tree, rel] of taskBlocked) {
  test(`task worktree blocks ${name}`, () => {
    const r = runIn(tree, rel);
    assert.equal(r.status, 2, r.stderr);
    assert.match(r.stderr, /Blocked by/);
  });
}

test("the block message names the task and its patterns", () => {
  const r = runIn(task1, "other/file.txt");
  assert.match(r.stderr, /T01/);
  assert.match(r.stderr, /web\/src\/\*\*/);
});

const taskAllowed = [
  ["a file matched by `**`", task1, "web/src/deep/er/a.ts"],
  ["a file matched by {a,b}", task1, "web/e2e/b.spec.ts"],
  ["an exact path", task1, "scripts/x.sh"],
  ["a file under a trailing-slash folder", task1, "docs/folder/sub/n.md"],
  ["a file matched by `*`", task1, "src/Main.kt"],
  ["the task's report", task1, "docs/reports/001-x/2026-12-03-T01-report.md"],
  ["a two-digit task (T10 is not T1)", worktree("t10", "task/001-x/10-tenth", "spec/001-x"), "ten/a/b.txt"],
];
for (const [name, tree, rel] of taskAllowed) {
  test(`task worktree allows ${name}`, () => {
    const r = runIn(tree, rel);
    assert.equal(r.status, 0, r.stderr);
  });
}

test("the main checkout, a session branch and a detached HEAD stay unrestricted", () => {
  assert.equal(runIn(tRoot, "anything/at/all.txt").status, 0);
  assert.equal(runIn(session, "anything/at/all.txt").status, 0);
  assert.equal(runIn(detached, "anything/at/all.txt").status, 0);
});

test("the other rules still apply inside a task worktree", () => {
  assert.equal(runIn(task1, "LICENSE").status, 2);
});

// --- Bash writes: redirections, tee, sed -i, perl -i, cp and mv get the same rules -----------------------
const runBash = (command, cwd) =>
  spawnSync("node", [guard], {
    input: JSON.stringify({ tool_name: "Bash", cwd, tool_input: { command } }),
    encoding: "utf8",
  });

const bashBlocked = [
  ["sed -i on LICENSE", root, "sed -i 's/a/b/' LICENSE"],
  ["a redirection into LICENSE", root, "echo x > LICENSE"],
  ["an appending redirection into an accepted ADR", root, "echo x >>docs/discussion/adr/0001-a.md"],
  ["tee -a into LICENSE after a pipe", root, "printf x | tee -a /dev/null LICENSE"],
  ["a fd redirection into LICENSE", root, "make 2> LICENSE"],
  ["&> into LICENSE", root, "make &> LICENSE"],
  ["sed -i with -e on a published migration", root, "sed -E -i.bak -e 's/a/b/' adapters/x/src/main/sqldelight/migrations/1.sqm"],
  ["a write after a literal cd", root, "cd docs/discussion && echo x > adr/0001-a.md"],
  ["sed -i outside the allowed files of a task", task1, "sed -i 's/@pending//' other/a.feature"],
  ["perl -pi outside the allowed files of a task", task1, "perl -pi -e 's/a/b/' other/a.txt"],
  ["cp into a file outside the allowed files", task1, "cp web/src/a.ts other/b.ts"],
  ["mv into an existing folder outside the allowed files", task1, "mv x.txt specs"],
  ["a heredoc written into a file outside the allowed files", task1, "cat > other/n.txt <<'EOF'\nweb/src/a.ts\nEOF"],
];
for (const [name, cwd, command] of bashBlocked) {
  test(`Bash: blocks ${name}`, () => {
    const r = runBash(command, cwd);
    assert.equal(r.status, 2, r.stderr);
    assert.match(r.stderr, /Blocked by .*Bash command/);
  });
}

const bashAllowed = [
  ["a quoted >", root, "echo 'a > LICENSE' \"b >> LICENSE\""],
  ["reading LICENSE and duplicating fds", root, "grep -n x LICENSE 2>&1 | head >&2"],
  ["discarding output", root, "cat LICENSE > /dev/null 2>&1"],
  ["sed without -i", root, "sed -n 1p LICENSE"],
  ["a target built from a variable", root, 'F=LICENSE; sed -i s/a/b/ "$F"'],
  ["a heredoc body that mentions a redirection", root, "git commit -F - <<'EOF'\nsee > LICENSE\nEOF\necho done"],
  ["a log outside the repository", root, "node x.js > /tmp/guard-test-log.txt"],
  ["a comment", root, "true # > LICENSE"],
  ["sed -i inside the allowed files of a task", task1, "sed -i 's/a/b/' web/src/a.ts"],
  ["the task report", task1, "echo x >> docs/reports/001-x/2026-12-03-T01-report.md"],
  ["a write after a literal cd into an allowed folder", task1, "cd web && echo x > src/a.ts"],
  ["cp into an allowed file", task1, "cp other/a.ts web/src/a.ts"],
  ["any write in a session worktree", session, "echo x > anything.txt"],
];
for (const [name, cwd, command] of bashAllowed) {
  test(`Bash: allows ${name}`, () => {
    const r = runBash(command, cwd);
    assert.equal(r.status, 0, r.stderr);
  });
}

test("Bash: ignores a payload without a command", () => {
  assert.equal(runBash(undefined, root).status, 0);
});
