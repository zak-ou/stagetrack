"use client";

export type Profile = { id: string; firstName: string; lastName: string; email: string; role: string };
type Fields = Record<string, string>;
export type Payload = Record<string, string | boolean | null | Record<string,string>[]>;
type Access = { accessToken: string };
const base = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";
let access = "";
let pending: Promise<void> | undefined;
let generation = 0;

class ApiError extends Error {
  constructor(readonly status: number, message: string) { super(message); }
}

async function request<T>(path: string, method: string, data?: Payload, jwt?: string): Promise<T> {
  const response = await fetch(base + "/api/v1/" + path, {
    method, credentials: "include", cache: "no-store",
    headers: {
      "X-StageTrack": "1",
      ...(data && { "Content-Type": "application/json" }),
      ...(jwt && { Authorization: "Bearer " + jwt }),
    },
    body: data && JSON.stringify(data),
    signal: AbortSignal.timeout(path.startsWith("ai/") ? 190000 : 15000),
  }).catch(() => { throw new Error("Service inaccessible. Vérifiez votre connexion."); });
  const body = response.status === 204 ? undefined : await response.json().catch(() => null);
  if (!response.ok) {
    const messages: Record<number, string> = {
      400: body?.detail?.startsWith("Mot de passe") ? body.detail : "Vérifiez les champs du formulaire.",
      401: "Adresse e-mail ou mot de passe incorrect.",
      403: "Accès refusé.",
      409: "Cette adresse e-mail est déjà utilisée.",
      429: "Trop de tentatives. Réessayez dans cinq minutes.",
    };
    const detail = path.startsWith("users/") || path.startsWith("auth/") ? undefined :
      response.status === 404 ? "Fiche introuvable." :
      [400,409].includes(response.status) ? body?.detail : undefined;
    if(path.startsWith("ai/") && [400,429,502,503,504].includes(response.status))
      throw new ApiError(response.status,body?.detail ?? "Service IA indisponible.");
    throw new ApiError(response.status, detail ?? messages[response.status] ?? "Une erreur est survenue.");
  }
  return body;
}

async function exclusive<T>(task: () => Promise<T>): Promise<T> {
  if (navigator.locks) return await navigator.locks.request("stagetrack-session", task);
  return task();
}

// Never retry a pending edit under a different account after another tab signed in.
function subject(token: string): string {
  return JSON.parse(atob(token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/"))).sub;
}

function renew() {
  const version = generation;
  pending ??= exclusive(async () => {
    if (version !== generation) throw new Error("Session fermée.");
    const result = await request<Access>("auth/refresh", "POST");
    if (access && subject(access) !== subject(result.accessToken)) {
      window.location.replace("/dashboard");
      throw new Error("Le compte actif a changé.");
    }
    access = result.accessToken;
  }).finally(() => { pending = undefined; });
  return pending;
}

export async function personal<T>(suffix = "", changes?: Fields): Promise<T> {
  return api<T>("users/me" + suffix, changes ? "PATCH" : "GET", changes);
}

export async function api<T>(path: string, method = "GET", body?: Payload): Promise<T> {
  return authenticated(() => request<T>(path, method, body, access));
}

async function authenticated<T>(send:()=>Promise<T>): Promise<T> {
  try {
    if (!access) await renew();
    const previous = access;
    try { return await send(); }
    catch (error) {
      if (!(error instanceof ApiError && error.status === 401)) throw error;
      if (previous === access) await renew();
      return await send();
    }
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      access = "";
      window.location.replace(window.location.pathname+window.location.search==="/settings/extensions?connect=1"?"/login?extension=1":"/login");
    }
    throw error;
  }
}

export function register(fields: Fields) {
  return request<Profile>("auth/register", "POST", fields);
}

export function login(fields: Fields) {
  return exclusive(async () => {
    const result = await request<Access>("auth/login", "POST", fields);
    generation++;
    access = result.accessToken;
  });
}

export function logout() {
  generation++;
  access = "";
  return exclusive(() => request<void>("auth/logout", "POST"));
}

export function upload<T>(path:string, body:FormData, progress:(percent:number)=>void) {
  return authenticated(() => new Promise<T>((resolve,reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open("POST",base+"/api/v1/"+path);
    xhr.setRequestHeader("Authorization","Bearer "+access);
    xhr.setRequestHeader("X-StageTrack","1");
    xhr.responseType="json";
    xhr.timeout=120000;
    xhr.upload.onprogress = e => { if(e.lengthComputable) progress(Math.round(100*e.loaded/e.total)); };
    xhr.onload = () => {
      if(xhr.status===201) resolve(xhr.response);
      else reject(new ApiError(xhr.status,xhr.status===413?"Fichier trop volumineux.":
        xhr.status===400?xhr.response?.detail ?? "Fichier incorrect.":"Impossible d’importer ce fichier."));
    };
    xhr.onerror=xhr.ontimeout=()=>reject(new Error("Service inaccessible. Consultez la bibliothèque avant de réessayer."));
    xhr.send(body);
  }));
}

export function fileBlob(id:string, preview=false) {
  return privateFile("document-versions/"+id+(preview?"/preview":"/download"));
}

export function privateFile(path:string){
  return authenticated(async () => {
    const response=await fetch(base+"/api/v1/"+path,{
      headers:{Authorization:"Bearer "+access},cache:"no-store"
    });
    if(!response.ok) throw new ApiError(response.status,"Fichier indisponible.");
    return response.blob();
  });
}
