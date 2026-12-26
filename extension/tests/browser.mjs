import { chromium, expect } from "../../frontend/node_modules/@playwright/test/index.mjs";
import { resolve } from "node:path";
import { randomUUID } from "node:crypto";
import { readFileSync } from "node:fs";

const dist = resolve("dist");
const ctx = await chromium.launchPersistentContext("", {
  executablePath: process.env.CHROMIUM_PATH || chromium.executablePath(),
  headless: true,
  ignoreDefaultArgs: ["--disable-extensions"],
  args: ["--disable-extensions-except=" + dist, "--load-extension=" + dist],
});
ctx.setDefaultTimeout(12000);
try {
  const worker = ctx.serviceWorkers()[0] || (await ctx.waitForEvent("serviceworker"));
  const url = new URL("popup.html", worker.url()).href;
  const popup = await ctx.newPage();
  const credentials = { email: randomUUID() + "@example.org", password: randomUUID() };
  const api = "http://localhost:8080/api/v1/auth/";
  const headers = { "X-StageTrack": "1" };
  expect(
    (
      await ctx.request.post(api + "register", {
        headers,
        data: { ...credentials, firstName: "Test", lastName: "Extension" },
      })
    ).status(),
  ).toBe(201);

  await popup.goto(url);
  const event = ctx.waitForEvent("page");
  await popup.getByText("Se connecter").click();
  const consent = await event;
  await consent.locator('[name="email"]').fill(credentials.email);
  await consent.locator('[name="password"]').fill(credentials.password);
  await consent.getByRole("button", { name: "Se connecter", exact: true }).click();
  await consent.getByText("Autoriser l’extension").click();
  await consent.getByText(/Extension connectée/).waitFor();
  console.log("Consentement et PKCE validés");
  const form = await ctx.newPage();
  const fixture = await ctx.newPage();
  await fixture.route("http://localhost:3000/test-offre", (route) =>
    route.fulfill({ contentType: "text/html", body: readFileSync("tests/fixtures/job.html") }),
  );
  await fixture.goto("http://localhost:3000/test-offre");
  await fixture.bringToFront();
  await form.goto(url);
  await expect(form.locator("[name=title]")).toHaveValue("Stage Java");
  await form.locator("[name=title]").fill("Stage Java junior");
  if (process.env.POPUP_SCREENSHOT)
    await form.locator("body").screenshot({ path: process.env.POPUP_SCREENSHOT });
  // Simulate an unusable access token without exposing either token to a page.
  await worker.evaluate(async () => {
    const { pair } = await chrome.storage.session.get("pair");
    await chrome.storage.session.set({ pair: { ...pair, access: "expired" } });
  });
  await form.locator("#draft").click();
  await form.getByText("Offre enregistrée", { exact: true }).waitFor();
  await expect(form.getByText(/Consulter la candidature/)).toBeVisible();
  console.log("Capture, correction et brouillon validés");
  await fixture.bringToFront();
  await form.reload();
  await form.getByText("Vérifier les doublons").click();
  await form.getByText("Offre déjà enregistrée").waitFor();
  await fixture.close();
  await form.bringToFront();
  await form.reload();
  await form.getByText(/Page incompatible/).waitFor();
  await form.locator("[name=title]").fill("Designer");
  await form.locator("[name=company]").fill("Studio");
  await form.locator("[name=sourceUrl]").fill("https://example.org/job/2");
  await form.getByText("Enregistrer l’offre", { exact: true }).click();
  await form.getByText("Offre enregistrée", { exact: true }).waitFor();
  await form.getByText("Déconnexion").click();
  await form.getByText("Se connecter").waitFor();
  console.log("Doublon, saisie manuelle et déconnexion validés");
  const reconnect = ctx.waitForEvent("page");
  await form.getByText("Se connecter").click();
  const settings = await reconnect;
  await settings.getByText("Autoriser l’extension").click();
  await settings.getByText(/Extension connectée/).waitFor();
  settings.on("dialog", (dialog) => dialog.accept());
  await settings.getByText("Révoquer", { exact: true }).click();
  await settings.getByText("Session révoquée.").waitFor();
  const revoked = await ctx.newPage();
  await revoked.goto(url);
  await revoked.getByText(/Page incompatible/).waitFor();
  await revoked.locator("[name=title]").fill("Test");
  await revoked.locator("[name=company]").fill("Test");
  await revoked.locator("[name=sourceUrl]").fill("https://example.org/job/3");
  await revoked.getByText("Enregistrer l’offre", { exact: true }).click();
  await revoked.getByText(/Session expirée/).waitFor();
  console.log("Reconnexion et révocation depuis le site validées");
} catch (e) {
  for (const p of ctx.pages())
    console.log(
      p.url().split("?")[0],
      (
        await p
          .locator("body")
          .innerText({ timeout: 800 })
          .catch(() => "")
      )
        .replace(/\S+@example.org/g, "")
        .slice(0, 320),
    );
  throw e;
} finally {
  await ctx.close();
}
