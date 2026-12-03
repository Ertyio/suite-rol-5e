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
