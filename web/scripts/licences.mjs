// SPDX-License-Identifier: AGPL-3.0-or-later

// Dependency licence check for the web app (FR-015, ADR-0008 and its amendment).
//   node scripts/licences.mjs   runs the fixtures, then checks node_modules against licences.config.json
// The production tree (dependencies, transitively) uses the "dependencies" allowlist; every other installed
// package is build/test-only and uses "dependencies" plus "devDependencies". Not part of `npm run check`.
import { readFile } from "node:fs/promises";
import process from "node:process";
import { URL, fileURLToPath } from "node:url";
import { init } from "license-checker-rseidelsohn";

const here = (file) => fileURLToPath(new URL(file, import.meta.url));

const NOT_A_LICENCE = new Set(["UNKNOWN", "UNLICENSED", "SEE", "AND", "OR", "WITH"]);
const isLicenceId = (token) =>
  /^[A-Za-z0-9][A-Za-z0-9.+-]*$/.test(token) && !NOT_A_LICENCE.has(token.toUpperCase());

/** "-only", "-or-later" and a trailing "+" are folded into the base id. */
const fold = (id) => id.trim().replace(/(-only|-or-later|\+)$/, "");

/**
 * Evaluates an SPDX expression (ids, AND, OR, parentheses; AND binds tighter than OR).
 * Returns { ok, unknown }: ok when the expression is satisfied; unknown when an id is not an id at all
 * (UNKNOWN, UNLICENSED, "SEE LICENSE IN ...", a guessed "MIT*", ...).
 */
export function evaluate(expression, allowed) {
  const tokens = expression.match(/\(|\)|[^\s()]+/g) ?? [];
  let position = 0;
  let unknown = tokens.length === 0;
  const parseOr = () => {
    let result = parseAnd();
    while (tokens[position] === "OR") {
      position += 1;
      result = parseAnd() || result;
    }
    return result;
  };
  const parseAnd = () => {
    let result = parseAtom();
    while (tokens[position] === "AND") {
      position += 1;
      result = parseAtom() && result;
    }
    return result;
  };
  const parseAtom = () => {
    const token = tokens[position++];
    if (token === "(") {
      const result = parseOr();
      position += 1; // ")"
      return result;
    }
    if (token === undefined || !isLicenceId(token)) {
      unknown = true;
      return false;
    }
    return allowed.has(fold(token));
  };
  const ok = parseOr();
  if (position < tokens.length) unknown = true; // trailing garbage, e.g. "SEE LICENSE IN LICENSE"
  return { ok: ok && !unknown, unknown };
}

const licenceText = (licences) =>
  Array.isArray(licences) ? licences.join(" OR ") : String(licences);

/**
 * Returns one message per violating package. runtime and dev map "name@version" to the licence(s) found.
 * Several licences in an array are alternatives (OR).
 */
export function violations(config, runtime, dev) {
  const runtimeAllowed = new Set(config.dependencies.map(fold));
  const buildTestAllowed = new Set([...config.dependencies, ...config.devDependencies].map(fold));
  const messages = [];
  const applied = [];
  const check = (packages, allowed, label) => {
    for (const [id, licences] of Object.entries(packages)) {
      const text = licenceText(licences);
      const { ok, unknown } = evaluate(text, allowed);
      if (ok) continue;
      const name = id.slice(0, id.lastIndexOf("@"));
      // Exceptions never apply to the production tree (owner decision C02).
      const exception =
        label === "runtime"
          ? undefined
          : config.exceptions.find((e) => e.package === name && e.licence === text);
      if (exception) {
        applied.push(`${id} (${text}): ${exception.reason}`);
        continue;
      }
      messages.push(
        unknown
          ? `${id} has an unknown licence "${text}", not allowed for ${label} dependencies`
          : `${id} has licence "${text}", not allowed for ${label} dependencies`,
      );
    }
  };
  check(runtime, runtimeAllowed, "runtime");
  check(dev, buildTestAllowed, "build/test");
  return { messages, applied };
}

function installedLicences(options) {
  return new Promise((resolve, reject) => {
    init({ start: process.cwd(), excludePrivatePackages: true, ...options }, (error, packages) => {
      if (error) {
        reject(error);
        return;
      }
      resolve(
        Object.fromEntries(Object.entries(packages).map(([id, info]) => [id, info.licenses])),
      );
    });
  });
}

async function runFixtures() {
  const { cases } = JSON.parse(await readFile(here("licences.fixtures.json"), "utf8"));
  const config = JSON.parse(await readFile(here("../licences.config.json"), "utf8"));
  const problems = [];
  for (const fixture of cases) {
    // A fixture may bring its own exceptions to exercise them.
    const fixtureConfig = { ...config, exceptions: fixture.exceptions ?? config.exceptions };
    const { messages } = violations(fixtureConfig, fixture.runtime, fixture.dev);
    const failed = messages.length > 0;
    const text = messages.join("\n");
    const outcome = failed ? "failed" : "passed";
    if (failed !== fixture.expectFailure) {
      problems.push(
        `${fixture.name}: expected ${fixture.expectFailure ? "a failure" : "a pass"} but got ${failed ? text : "a pass"}`,
      );
      process.stdout.write(`licence fixture "${fixture.name}": UNEXPECTED: ${outcome}\n`);
      continue;
    }
    const missing = (fixture.mustMention ?? []).filter((needle) => !text.includes(needle));
    if (missing.length > 0) {
      problems.push(`${fixture.name}: message does not mention ${missing.join(", ")}: ${text}`);
      process.stdout.write(
        `licence fixture "${fixture.name}": UNEXPECTED: ${outcome} without ${missing.join(", ")}\n`,
      );
      continue;
    }
    // Printed only after the comparison above, so the line states what was observed.
    process.stdout.write(
      `licence fixture "${fixture.name}": ${failed ? "fails as expected" : "passes as expected"}\n`,
    );
  }
  if (problems.length > 0) {
    throw new Error(`Licence fixtures failed:\n${problems.map((p) => `  - ${p}`).join("\n")}`);
  }
}

async function main() {
  await runFixtures();
  const config = JSON.parse(await readFile(here("../licences.config.json"), "utf8"));
  const runtime = await installedLicences({ production: true });
  const everything = await installedLicences({});
  const dev = Object.fromEntries(Object.entries(everything).filter(([id]) => !(id in runtime)));
  const { messages, applied } = violations(config, runtime, dev);
  for (const line of applied) process.stdout.write(`licence exception: ${line}\n`);
  if (messages.length > 0) {
    throw new Error(`Licence check failed:\n${messages.map((m) => `  - ${m}`).join("\n")}`);
  }
  process.stdout.write(
    `Licence check: ${Object.keys(runtime).length} runtime and ${Object.keys(dev).length} build/test packages are allowed (${applied.length} exceptions)\n`,
  );
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  main().catch((error) => {
    process.stderr.write(`${error.message}\n`);
    process.exit(1);
  });
}
