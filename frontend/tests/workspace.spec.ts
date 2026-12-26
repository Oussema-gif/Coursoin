import { expect, test } from "@playwright/test";

test.use({ baseURL: "http://127.0.0.1:" + (process.env.WEB_PORT || "8180") });

test("login validates both fields and reports a rejected login", async ({ page }) => {
  await page.goto("/login");
  await page.getByRole("button", {name:"Sign in"}).click();
  await expect(page.getByRole("alert")).toHaveCount(2);
  await expect(page.getByLabel("Username or email")).toBeFocused();
  await page.keyboard.type("nonexistent@example.invalid");
  await page.keyboard.press("Tab");
  await page.keyboard.type(crypto.randomUUID());
  await page.keyboard.press("Enter");
  await expect(page.getByRole("alert")).toContainText("Unable to sign in");
});

test("session survives reload and keyboard search opens the patient directory", async ({ page }) => {
  const errors: string[] = [];
  page.on("pageerror", error => errors.push(error.message));
  await page.goto("/");
  await page.getByLabel("Username or email").fill("admin");
  await page.getByLabel("Password").fill(process.env.ADMIN_PASSWORD!);
  await page.keyboard.press("Enter");
  await expect(page.getByText("API health")).toBeVisible();
  await page.reload();
  await expect(page.getByText("API health")).toBeVisible();
  for (const width of [1440, 1100, 768, 390]) {
    await page.setViewportSize({width,height:850});
    await expect(page.getByRole("heading",{name:"Quick actions"})).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
    if (process.env.CAPTURE_DIR) await page.screenshot({path:process.env.CAPTURE_DIR + "/dashboard-" + width + ".png"});
  }
  await page.keyboard.press("Control+k");
  const search = page.getByRole("dialog").getByRole("textbox");
  await expect(search).toBeFocused();
  await search.fill("patients");
  await search.press("Enter");
  const patients = page.getByLabel("Search patients");
  await patients.fill("no-such-synthetic-patient");
  await expect(page.getByText("No matching patient")).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390);
  await patients.fill("Smoke");
  await expect(page.getByText("Smoke Patient").first()).toBeVisible();
  await page.getByRole("button", { name: "Register patient" }).click();
  await page.locator("#medicalRecordNumber").fill("UI-" + Date.now());
  await page.locator("#firstName").fill("Demo");
  await page.locator("#lastName").fill("Synthetic");
  await page.locator("#dateOfBirth").fill("1990-04-05");
  await page.locator("#sex").selectOption("OTHER");
  await page.getByRole("button", {name:"Create patient"}).click();
  await expect(page.getByText("Demo Synthetic").first()).toBeVisible();
  await page.getByRole("button",{name:"Open navigation"}).click();
  await page.getByRole("button",{name:"Sign out"}).last().click();
  await expect(page.getByLabel("Password")).toBeVisible();
  expect(errors).toEqual([]);
});
