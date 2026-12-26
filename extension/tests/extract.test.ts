// @vitest-environment jsdom
import { describe, it, expect, vi } from "vitest";
import { readFileSync } from "node:fs";
import { extract } from "../src/extractors";
import { isJob } from "../src/types/job";
import { post, Expired } from "../src/services/api";

function fixture(name: string, url = "https://example.org/offre?utm_medium=email&id=6#x") {
  const html = readFileSync("tests/fixtures/" + name + ".html", "utf8");
  return extract(new DOMParser().parseFromString(html, "text/html"), url);
}
describe("extraction locale", () => {
  it("LinkedIn", () =>
    expect(fixture("linkedin", "https://www.linkedin.com/jobs/view/123")).toMatchObject({
      source: "LINKEDIN",
      company: "Atelier Delta",
      title: "Stage Développement",
      location: "Lyon",
    }));
  it("Indeed", () =>
    expect(fixture("indeed", "https://fr.indeed.com/viewjob?jk=123")).toMatchObject({
      source: "INDEED",
      company: "Espace",
      title: "Dev Web",
      description: "Front-end",
    }));
  it("JSON-LD prioritaire, texte seul", () =>
    expect(fixture("job")).toMatchObject({
      title: "Stage Java",
      company: "Atelier Delta",
      location: "Paris",
      requiredSkills: "Java, SQL",
      workMode: "REMOTE",
      employmentType: "INTERNSHIP",
      description: "Développement",
      publishedAt: "2026-03-01",
      deadline: "2026-04-04",
    }));
  it("générique et données absentes", () =>
    expect(fixture("generic")).toMatchObject({
      company: "Exemple",
      title: "Ingénieur",
      requiredSkills: "",
      employmentType: "",
      sourceUrl: "https://example.org/offre?id=6",
    }));
  it("page vide et messages invalides", () => {
    expect(extract(document, "https://example.org").title).toBe("");
    expect(isJob({ title: "abc" })).toBe(false);
    expect(isJob({ ...fixture("generic"), extra: true })).toBe(false);
    expect(() => extract(document, "chrome://settings")).toThrow();
  });
  it("erreur réseau et expiration", async () => {
    vi.stubGlobal("fetch", vi.fn().mockRejectedValueOnce(Error()).mockResolvedValueOnce({ status: 401 }));
    await expect(post("capture", {})).rejects.toThrow("Connexion impossible");
    await expect(post("capture", {})).rejects.toBeInstanceOf(Expired);
    vi.unstubAllGlobals();
  });
});
