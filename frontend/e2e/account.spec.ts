import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";

test("private pages require a session", async ({page}) => {
  for (const route of ["/documents","/documents/new","/dashboard", "/settings/profile", "/settings/security", "/companies", "/offers/new", "/applications", "/board", "/calendar", "/reminders", "/notifications", "/settings/notifications"]) {
    await page.goto(route);
    await expect(page).toHaveURL(/\/login/);
  }
});

test("registration, renewal, profile, password and logout", async ({page, context}) => {
  const email = randomUUID() + "@example.org";
  const password = randomUUID();
  const next = randomUUID();
  const fill = (key: string, value: string) => page.locator('input[name="' + key + '"]').fill(value);
  const submit = () => page.locator("form button").click();
  const login = async (secret: string) => {
    await fill("email", email);
    await fill("password", secret);
    await submit();
  };
  await page.setViewportSize({width: 375, height: 820});
  await page.goto("/register");
  await submit();
  await expect(page.locator("input:invalid").first()).toBeVisible();
  await fill("firstName", "Lina");
  await fill("lastName", "Martin");
  await fill("email", email);
  await fill("password", password);
  await fill("confirm", next);
  await submit();
  await expect(page.locator("form").getByRole("alert")).toContainText("correspondent");
  await fill("confirm", password);
  await submit();
  await expect(page.getByRole("status")).toContainText("Compte créé");
  await login(next);
  await expect(page.locator("form").getByRole("alert")).toContainText("incorrect");
  await login(password);
  await expect(page.getByRole("heading", {level: 1})).toContainText("Lina");
  const refresh = async () => (await context.cookies()).find(c => c.name === "refresh");
  const before = await refresh();
  expect(before?.httpOnly).toBe(true);
  await page.reload();
  await expect(page.getByRole("heading", {level: 1})).toContainText("Lina");
  expect((await refresh())?.value !== before?.value).toBeTruthy();
  await page.getByText("Voir mon profil").click();
  await fill("firstName", "Lou");
  await submit();
  await expect(page.getByRole("status")).toContainText("enregistré");
  const menu = page.getByRole("button", {name: "Ouvrir le menu"});
  const drawer = page.getByRole("dialog", {name: "Navigation"});
  await menu.click();
  await expect(drawer.getByRole("link", {name:"Profil"})).toHaveAttribute("aria-current","page");
  await page.keyboard.press("Escape");
  await expect(menu).toBeFocused();
  await menu.press("Enter");
  await drawer.getByRole("link", {name:"Sécurité"}).click();
  await expect(drawer).toBeHidden();
  await fill("currentPassword", password);
  await fill("newPassword", next);
  await fill("confirm", next);
  await submit();
  await expect(page.getByRole("status")).toContainText("modifié");
  await page.setViewportSize({width: 1280, height: 800});
  await login(next);
  await expect(page.getByRole("heading", {level: 1})).toContainText("Lou");
  await expect(page.getByRole("navigation", {name:"Espace personnel"})
    .getByRole("link", {name:"Dashboard"})).toHaveAttribute("aria-current","page");
  await expect(page.locator(".workspace")).toHaveCSS("color-scheme","dark");
  await page.getByText("Déconnexion").click();
  await expect(page).toHaveURL(/\/login/);
  expect(await refresh()).toBeUndefined();
  await page.goto("/dashboard");
  await expect(page).toHaveURL(/\/login/);
});
