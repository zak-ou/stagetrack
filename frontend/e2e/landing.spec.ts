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
    const cards = page.locator("#produits .product");
    await expect(cards).toHaveCount(7);
    await expect(cards.first()).toHaveCSS("grid-column-start", width === 360 ? "auto" : "span 2");
    const calendar = page.getByRole("button", { name: "Calendrier" });
    await calendar.click();
    await expect(calendar).toHaveAttribute("aria-pressed", "true");
    await expect(page.locator("#apercu h3").first()).toHaveText("Relance le 12 juin");
    await page.getByRole("button", { name: "Entreprises" }).click();
    await expect(page.locator("#apercu h3").first()).toHaveText("Forma");
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
  });
}
