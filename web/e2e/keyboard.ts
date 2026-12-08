// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, type Locator, type Page } from "@playwright/test";

/**
 * Mantine resets a selector's highlighted option in a zero-delay timer when its list opens; an ArrowDown pressed before
 * that timer runs is undone, and Enter then selects nothing. Running the page's pending zero-delay timers first avoids it.
 */
export async function runPendingTimers(page: Page) {
  await page.evaluate(() => new Promise((resolve) => setTimeout(resolve, 0)));
}

/**
 * Types `text` into a Mantine selector and picks its first option with ArrowDown + Enter. It waits until no other list
 * is open (a closing list still shows every option), runs the pending timers, checks the highlighted option and checks
 * that Enter closed the list.
 */
export async function pickWithKeys(page: Page, box: Locator, text: string, replace = false) {
  await expect(page.getByRole("listbox")).toHaveCount(0);
  await box.focus();
  if (replace) await page.keyboard.press("ControlOrMeta+A");
  await page.keyboard.type(text);
  const listbox = page.getByRole("listbox");
  await expect(listbox.getByRole("option").first()).toContainText(text);
  await runPendingTimers(page);
  await page.keyboard.press("ArrowDown");
  await expect(listbox.locator("[data-combobox-selected]")).toContainText(text);
  await page.keyboard.press("Enter");
  await expect(listbox).toHaveCount(0);
  await expect(box).toHaveValue(new RegExp(text));
}
