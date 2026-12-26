import { expect, test } from "@playwright/test";

test.use({ timezoneId: "UTC", baseURL: "http://127.0.0.1:" + (process.env.WEB_PORT || "8180") });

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
  // Drop the bearer token once and exercise the real API's 401 + retry path.
  const refreshed = page.waitForResponse(r => r.url().endsWith("/auth/refresh") && r.ok());
  await page.route("**/api/v1/patients?**", route => {
    const headers = { ...route.request().headers(), authorization: "" };
    return route.continue({ headers });
  }, { times: 1 });
  await page.keyboard.press("Control+k");
  const search = page.getByRole("dialog").getByRole("textbox");
  await expect(search).toBeFocused();
  await search.fill("patients");
  await search.press("Enter");
  await refreshed;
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

test("booking conflict is explained, a free slot can be booked and a paid invoice opened", async ({ page }) => {
  await page.goto("/login");
  await page.getByLabel("Username or email").fill("admin");
  await page.getByLabel("Password").fill(process.env.ADMIN_PASSWORD!);
  await page.keyboard.press("Enter");
  await page.getByRole("link", {name:"Schedule appointment"}).click();
  await page.getByLabel("Find patient").fill("Smoke");
  await page.getByRole("button", {name:/Smoke Patient/}).first().click();
  await page.getByRole("combobox").selectOption("1");
  const nextWeek = new Date();
  nextWeek.setUTCDate(nextWeek.getUTCDate() + 7);
  const day = nextWeek.toISOString().slice(0,10);
  const schedule = async (hour: string) => {
    await page.getByLabel("Scheduled start").fill(day + "T" + hour + ":00");
    await page.getByLabel("Scheduled end").fill(day + "T" + hour + ":30");
    await page.getByLabel("Reason").fill("Synthetic follow-up");
    await page.getByRole("button", { name:"Schedule appointment" }).click();
  };
  await schedule("10");
  await expect(page.getByRole("alert")).toContainText("overlapping");
  await schedule("11");
  await page.getByLabel("Appointment date").fill(day);
  await expect(page.getByText("Synthetic follow-up")).toBeVisible();
  await page.getByRole("link", {name:"Invoices",exact:true}).click();
  await page.getByLabel("Search billing patients").fill("Smoke");
  await page.getByRole("button",{name:/Smoke Patient/}).first().click();
  await page.getByRole("button",{name:/PAID/}).first().click();
  await expect(page.getByRole("button",{name:"Print invoice"})).toBeVisible();
  await expect(page.getByText(/Paid 50 USD/)).toBeVisible();
});
