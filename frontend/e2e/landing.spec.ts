import { test, expect } from "@playwright/test";

for (const width of [360, 1280]) {
  test("Accueil StageTrack à " + width + " px", async ({ page }) => {
    await page.setViewportSize({ width, height: 800 });
    await page.goto("/");
    await expect(page.getByRole("link", { name: "Se connecter" })).toHaveAttribute("href", "/login");
    await expect(page.getByRole("link", { name: "Créer mon espace" })).toHaveAttribute("href", "/register");
    await page.getByRole("link", { name: /Découvrir le Kanban/ }).click();
    await expect(page).toHaveURL(/#apercu$/);
    await expect(page.locator("#apercu article")).toHaveCount(3);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
  });
}
