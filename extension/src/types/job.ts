export const limits = {
  title: 180,
  company: 180,
  location: 180,
  description: 10000,
  requiredSkills: 2000,
  employmentType: 24,
  workMode: 16,
  publishedAt: 10,
  deadline: 10,
  sourceUrl: 2048,
  source: 24,
};
export type Job = Record<keyof typeof limits, string>;
export const blank = Object.fromEntries(Object.keys(limits).map((key) => [key, ""])) as Job;
export function isJob(value: unknown): value is Job {
  return (
    !!value &&
    typeof value === "object" &&
    Object.keys(value).length === Object.keys(limits).length &&
    Object.entries(limits).every(([key, max]) => {
      const field = (value as Record<string, unknown>)[key];
      return typeof field === "string" && field.length <= max;
    })
  );
}
export type Result = {
  match: "NONE" | "EXACT" | "POSSIBLE" | "SAVED";
  offerId?: string;
  applicationId?: string;
};
