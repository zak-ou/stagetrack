export const WEB = "http://localhost:3000";
const API = "http://localhost:8080/api/v1/extension/";
export class Expired extends Error {
  constructor() {
    super("Session expirée. Reconnectez-vous.");
  }
}
export async function post<T>(path: string, body: unknown, token?: string): Promise<T> {
  const response = await fetch(API + path, {
    method: "POST",
    credentials: "omit",
    cache: "no-store",
    redirect: "error",
    signal: AbortSignal.timeout(15000),
    headers: { "Content-Type": "application/json", ...(token ? { Authorization: "Bearer " + token } : {}) },
    body: JSON.stringify(body),
  }).catch(() => {
    throw Error("Connexion impossible. Vérifiez le réseau puis réessayez.");
  });
  if (response.status === 401) throw new Expired();
  if (!response.ok) {
    const detail = (await response.json().catch(() => null))?.detail;
    throw Error(
      response.status === 400 && typeof detail === "string"
        ? detail.slice(0, 200)
        : "Opération impossible. Vérifiez les informations.",
    );
  }
  return response.status === 204 || path === "auth/logout" ? (undefined as T) : response.json();
}
