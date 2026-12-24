export async function getJson<T>(path: string): Promise<T> {
  const base = process.env.API_URL ?? "http://localhost:8080";
  const response = await fetch(new URL(path, base), {
    cache: "no-store",
    signal: AbortSignal.timeout(3000),
  });
  if (!response.ok) throw new Error(`HTTP ${response.status}`);
  return response.json();
}
