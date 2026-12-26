import { blank, limits, type Job } from "../types/job";

export interface JobExtractor {
  accepts(url: URL): boolean;
  extract(page: Document): Partial<Job>;
}
function text(page: Document, selector: string) {
  const node = page.querySelector(selector);
  return (node?.getAttribute("content") || node?.getAttribute("datetime") || node?.textContent || "").trim();
}
function plain(value: unknown): string {
  if (Array.isArray(value)) return value.map(plain).filter(Boolean).join(", ");
  if (typeof value !== "string") return "";
  // Inert template avoids fetching resources from embedded HTML.
  const template = document.createElement("template");
  template.innerHTML = value.replace(/<(br|\/p|\/li)\b[^>]*>/gi, "\n");
  template.content.querySelectorAll("script,style,iframe,object").forEach((n) => n.remove());
  return (template.content.textContent || "").trim();
}
function contract(value: string) {
  return (
    [
      /^intern(ship)?$|^stage$/i,
      /^full[ _-]?time$|^temps plein$/i,
      /^part[ _-]?time$|^temps partiel$/i,
      /^freelance$/i,
      /^(apprenticeship|alternance|apprentissage)$/i,
      /^other$/i,
    ]
      .map((r, i) =>
        r.test(value.trim())
          ? ["INTERNSHIP", "FULL_TIME", "PART_TIME", "FREELANCE", "APPRENTICESHIP", "OTHER"][i]
          : "",
      )
      .find(Boolean) || ""
  );
}
function mode(value: string) {
  if (/hybrid/i.test(value)) return "HYBRID";
  if (/^(telecommute|remote|à distance|télétravail)$/i.test(value)) return "REMOTE";
  return /^(onsite|on-site|présentiel|sur site)$/i.test(value) ? "ONSITE" : "";
}
function date(value: string) {
  return value.match(/^\d{4}-\d\d-\d\d/)?.[0] || "";
}

export class JsonLdExtractor implements JobExtractor {
  accepts() {
    return true;
  }
  extract(page: Document): Partial<Job> {
    for (const node of page.querySelectorAll('script[type="application/ld+json"]')) {
      const data = node.textContent || "";
      if (data.length > 1000000) continue;
      try {
        const parsed = JSON.parse(data);
        const items = [parsed]
          .flat()
          .flatMap((v) => [v, ...(Array.isArray(v?.["@graph"]) ? v["@graph"] : [])]);
        const job = items.find((v) =>
          [v?.["@type"]].flat().some((t) => typeof t === "string" && /(^|\/)JobPosting$/.test(t)),
        );
        if (!job) continue;
        const address = [job.jobLocation].flat()[0]?.address;
        return {
          title: plain(job.title),
          company: plain(job.hiringOrganization?.name),
          location:
            typeof address === "string"
              ? plain(address)
              : plain([
                  address?.addressLocality,
                  address?.addressRegion,
                  address?.addressCountry?.name ?? address?.addressCountry,
                ]),
          description: plain(job.description),
          requiredSkills: plain(job.skills),
          employmentType: contract(plain(job.employmentType)),
          workMode: mode(plain(job.jobLocationType)),
          publishedAt: date(plain(job.datePosted)),
          deadline: date(plain(job.validThrough)),
        };
      } catch {
        continue;
      }
    }
    return {};
  }
}

export class GenericExtractor implements JobExtractor {
  accepts() {
    return true;
  }
  extract(page: Document) {
    return {
      title: text(page, '[itemprop="title"],[data-job-title],main h1,h1'),
      company: text(
        page,
        '[itemprop="hiringOrganization"] [itemprop="name"],[data-company-name],.job-company',
      ),
      location: text(page, '[itemprop="jobLocation"],[data-job-location],.job-location'),
      description: text(
        page,
        '[itemprop="description"],#job-description,.job-description,[data-job-description]',
      ),
      requiredSkills: text(page, '[itemprop="skills"],[data-job-skills]'),
      employmentType: contract(text(page, '[itemprop="employmentType"],[data-contract]')),
      workMode: mode(text(page, '[itemprop="jobLocationType"],[data-work-mode]')),
      publishedAt: date(text(page, '[itemprop="datePosted"]')),
      deadline: date(text(page, '[itemprop="validThrough"]')),
    };
  }
}

export class LinkedInExtractor implements JobExtractor {
  accepts(url: URL) {
    return /(^|\.)linkedin\.com$/.test(url.hostname) && url.pathname.startsWith("/jobs/");
  }
  extract(page: Document) {
    return {
      source: "LINKEDIN",
      title: text(page, ".job-details-jobs-unified-top-card__job-title,.top-card-layout__title"),
      company: text(page, ".job-details-jobs-unified-top-card__company-name,.topcard__org-name-link"),
      location: text(
        page,
        ".topcard__flavor--bullet,.job-details-jobs-unified-top-card__primary-description-container .tvm__text:first-child",
      ),
      description: text(page, "#job-details,.show-more-less-html__markup"),
    };
  }
}

export class IndeedExtractor implements JobExtractor {
  accepts(url: URL) {
    return /(^|\.)indeed\.(com|fr|ca|de|co\.uk|com\.au|es|it|be|ch|nl)$/.test(url.hostname);
  }
  extract(page: Document) {
    return {
      source: "INDEED",
      title: text(page, ".jobsearch-JobInfoHeader-title"),
      company: text(
        page,
        '[data-testid="inlineHeader-companyName"],.jobsearch-InlineCompanyRating-companyHeader',
      ),
      location: text(page, '[data-testid="inlineHeader-companyLocation"]'),
      description: text(page, "#jobDescriptionText"),
    };
  }
}

const strategies: JobExtractor[] = [
  new JsonLdExtractor(),
  new LinkedInExtractor(),
  new IndeedExtractor(),
  new GenericExtractor(),
];
export function extract(page: Document, href: string): Job {
  const url = new URL(href);
  if (!["https:", "http:"].includes(url.protocol) || url.username || url.password)
    throw Error("Page incompatible");
  url.hash = "";
  for (const key of [...url.searchParams.keys()]) {
    if (/^(utm_.*|trk|refid|trackingid|gclid|fbclid|token|access_token|session|signature|auth)$/i.test(key))
      url.searchParams.delete(key);
  }
  const job = { ...blank, sourceUrl: url.href.length <= 2048 ? url.href : "" };
  for (const strategy of strategies) {
    if (!strategy.accepts(url)) continue;
    const values = strategy.extract(page);
    for (const key of Object.keys(limits) as (keyof Job)[]) {
      if (!job[key] && values[key]) job[key] = values[key]!.trim().slice(0, limits[key]);
    }
  }
  job.source ||= "OTHER";
  return job;
}
