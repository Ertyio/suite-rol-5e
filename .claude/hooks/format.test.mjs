// SPDX-License-Identifier: AGPL-3.0-or-later
// Run with: node --test .claude/hooks/
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, realpathSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { after, test } from "node:test";
import { gradleModule, resolveTarget } from "./format.mjs";

const base = realpathSync(mkdtempSync(join(tmpdir(), "format test ")));
const repo = join(base, "wt repo");
const touch = (rel) => {
  mkdirSync(dirname(join(repo, rel)), { recursive: true });
  writeFileSync(join(repo, rel), "x\n");
  return join(repo, rel);
};
mkdirSync(repo);
assert.equal(spawnSync("git", ["init", "-q"], { cwd: repo }).status, 0);
const kt = touch("apps/api/src/main/kotlin/A.kt");
touch("apps/api/build.gradle.kts");
const ts = touch("web/src/a.ts");
const gen = touch("web/node_modules/x/a.ts");
const outside = join(base, "outside.kt");
writeFileSync(outside, "x\n");
after(() => rmSync(base, { recursive: true, force: true }));

const payload = (file, tool_name = "Edit") => ({ tool_name, cwd: "/nonexistent", tool_input: { file_path: file } });

test("a file in a repo resolves to that repo's root, not CLAUDE_PROJECT_DIR", () => {
  process.env.CLAUDE_PROJECT_DIR = "/somewhere/else";
  const t = resolveTarget(payload(ts));
  assert.equal(t.root, repo);
  assert.equal(t.rel, "web/src/a.ts");
});

test("Gradle module comes from the nearest build.gradle.kts", () => {
  const t = resolveTarget(payload(kt));
  assert.equal(gradleModule(t.root, t.file), "apps:api");
  assert.equal(gradleModule(repo, join(repo, "Root.kt")), null);
});

test("files outside any repo, ignored dirs and other tools are skipped", () => {
  assert.equal(resolveTarget(payload(outside)), null);
  assert.equal(resolveTarget(payload(gen)), null);
  assert.equal(resolveTarget(payload(ts, "Read")), null);
  assert.equal(resolveTarget(payload(join(repo, "missing.kt"))), null);
});
