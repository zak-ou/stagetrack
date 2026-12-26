import { WEB, post, Expired } from "../services/api";
import { isJob } from "../types/job";

const store = chrome.storage.session; // trusted extension contexts only, cleared on browser exit
type Pair = { access: string; refresh: string };
const key = /^[A-Za-z0-9_-]{43}$/;
const uuid = /^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/;
function encode(bytes: Uint8Array) {
  return btoa(String.fromCharCode(...bytes))
    .replaceAll("+", "-")
    .replaceAll("/", "_")
    .replaceAll("=", "");
}
function random() {
  return encode(crypto.getRandomValues(new Uint8Array(32)));
}
async function connect() {
  const state = random(),
    verifier = random();
  const challenge = encode(
    new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(verifier))),
  );
  const tab = await chrome.tabs.create({ url: "about:blank" });
  await store.set({ pending: { state, verifier, challenge, tab: tab.id, expires: Date.now() + 300000 } });
  await chrome.tabs.update(tab.id!, { url: WEB + "/settings/extensions?connect=1" });
}

async function authorize(msg: Record<string, unknown>, sender: chrome.runtime.MessageSender) {
  const pending = (await store.get("pending")).pending as
    | { tab: number; expires: number; state: string; challenge: string; verifier: string }
    | undefined;
  if (
    sender.url !== WEB + "/settings/extensions?connect=1" ||
    sender.frameId !== 0 ||
    !pending ||
    pending.tab !== sender.tab?.id ||
    pending.expires < Date.now()
  )
    throw Error("Autorisation expirée. Relancez la connexion depuis l’extension.");
  if (msg.type === "challenge") return { state: pending.state, challenge: pending.challenge };
  if (
    msg.type !== "authorize" ||
    msg.state !== pending.state ||
    typeof msg.code !== "string" ||
    !key.test(msg.code)
  )
    throw Error("Autorisation refusée.");
  await store.remove("pending");
  const pair = await post<Pair>("auth/token", {
    code: msg.code,
    state: pending.state,
    verifier: pending.verifier,
  });
  await store.set({ pair });
  return true;
}

async function detect() {
  const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
  if (!tab?.id || !/^https?:/.test(tab.url || "")) return null;
  try {
    await chrome.scripting.executeScript({ target: { tabId: tab.id }, files: ["content.js"] });
    const [response] = await chrome.scripting.executeScript({
      target: { tabId: tab.id },
      func: () => {
        const scope = globalThis as typeof globalThis & { stageTrackJob?: unknown };
        const data = scope.stageTrackJob;
        delete scope.stageTrackJob;
        return data;
      },
    });
    return isJob(response?.result) ? response.result : null;
  } catch {
    return null;
  }
}

async function handle(msg: Record<string, unknown>) {
  let pair = (await store.get("pair")).pair as Pair | undefined;
  if (msg.type === "session") return !!pair;
  if (msg.type === "connect" && !pair) return connect();
  if (!pair) throw new Expired();
  if (msg.type === "logout") {
    await post("auth/logout", { refresh: pair.refresh });
    await store.clear();
    return true;
  }
  if (msg.type === "detect") return detect();
  if (
    !["check", "save"].includes(String(msg.type)) ||
    !isJob(msg.job) ||
    typeof msg.requestId !== "string" ||
    !uuid.test(msg.requestId) ||
    (msg.updateId != null && (typeof msg.updateId !== "string" || !uuid.test(msg.updateId)))
  )
    throw Error("Requête invalide.");
  const body = {
    ...Object.fromEntries(Object.entries(msg.job).filter(([, v]) => v.trim())),
    requestId: msg.requestId,
    createApplication: msg.createApplication === true,
    updateId: msg.updateId,
    distinct: msg.distinct === true,
  };
  const path = msg.type === "check" ? "capture/check-duplicate" : "capture";
  try {
    return await post(path, body, pair.access);
  } catch (e) {
    if (!(e instanceof Expired)) throw e;
    pair = await post<Pair>("auth/refresh", { refresh: pair.refresh });
    await store.set({ pair });
    return post(path, body, pair.access);
  }
}

// Serialize refresh, logout and exchange across popup lifetimes.
let queue = Promise.resolve();
function run(action: () => Promise<unknown>, reply: (message: unknown) => void) {
  queue = queue.then(async () => {
    try {
      reply({ ok: true, value: await action() });
    } catch (e) {
      if (e instanceof Expired) await store.remove("pair");
      reply({ ok: false, error: (e as Error).message, expired: e instanceof Expired });
    }
  });
  return true;
}
chrome.runtime.onMessage.addListener((msg, sender, reply) => {
  if (
    sender.id !== chrome.runtime.id ||
    sender.url !== chrome.runtime.getURL("popup.html") ||
    !msg ||
    typeof msg !== "object"
  )
    return;
  return run(() => handle(msg), reply);
});
chrome.runtime.onMessageExternal.addListener((msg, sender, reply) => {
  if (!msg || typeof msg !== "object" || sender.origin !== WEB) return;
  return run(() => authorize(msg, sender), reply);
});
