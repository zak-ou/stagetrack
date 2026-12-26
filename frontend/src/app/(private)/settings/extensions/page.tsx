"use client";
import { useEffect, useState } from "react";
import { useData } from "../../../../features/tracking/data";
import { useSession } from "../../../../features/Session";
import { api } from "../../../../services/session";

type Device = { id: string; createdAt: string; expiresAt: string };
type Challenge = { challenge: string; state: string };
type Reply<T> = { ok: boolean; value: T; error?: string };
type Bridge = { chrome?: { runtime?: { sendMessage: <T>(id: string, body: unknown) => Promise<Reply<T>> } } };
const extension = "glaamldadcaoionmelkdfkidgepofkjm";
async function message<T>(body: unknown) {
  const runtime = (window as Bridge).chrome?.runtime;
  if (!runtime?.sendMessage) throw Error("Installez l’extension puis relancez la connexion depuis Chrome.");
  const answer = await runtime.sendMessage<T>(extension, body).catch(() => null);
  if (!answer?.ok) throw Error(answer?.error || "Extension inaccessible. Relancez la connexion.");
  return answer.value;
}

export default function Extensions() {
  const { user } = useSession();
  const [pending, set] = useState<Challenge>();
  const [busy, wait] = useState(false),
    [error, fail] = useState(""),
    [notice, notify] = useState("");
  const [revision, reload] = useState(0);
  const devices = useData<Device[]>("extension/sessions", revision);
  useEffect(() => {
    if (location.search === "?connect=1")
      message<Challenge>({ type: "challenge" })
        .then(set)
        .catch((e) => fail(e.message));
  }, []);
  async function act(id?: string) {
    fail("");
    notify("");
    wait(true);
    try {
      if (id) {
        await api("extension/sessions/" + id, "DELETE");
        notify("Session révoquée.");
      } else if (pending) {
        const grant = await api<{ code: string; state: string }>("extension/authorize", "POST", {
          ...pending,
        });
        await message({ type: "authorize", ...grant });
        set(undefined);
        history.replaceState(null, "", "/settings/extensions");
        notify("Extension connectée. Retournez sur une offre et cliquez sur StageTrack.");
      }
      reload((v) => v + 1);
    } catch (e) {
      fail((e as Error).message);
    } finally {
      wait(false);
    }
  }
  return (
    <div className="grid gap-6">
      <h1>Extension Chrome</h1>
      <p>Enregistrez les offres depuis leur page et préparez une candidature en brouillon.</p>
      {pending && (
        <section className="grid gap-4 bg-teal-50 rounded-xl p-5">
          <h2 className="font-bold">Connecter StageTrack à {user.email} ?</h2>
          <p>
            L’extension pourra vérifier les doublons, créer des entreprises, enregistrer ou mettre à jour des
            offres et préparer des candidatures. Aucun envoi au recruteur.
          </p>
          <div className="flex flex-wrap gap-3">
            <button className="primary" disabled={busy} onClick={() => act()}>
              Autoriser l’extension
            </button>
            <button
              className="secondary"
              disabled={busy}
              onClick={() => location.replace("/settings/extensions")}
            >
              Annuler
            </button>
          </div>
        </section>
      )}
      {(error || devices.error) && <p role="alert">{error || devices.error}</p>}
      {notice && <p role="status">{notice}</p>}
      <section>
        <h2 className="font-bold">Installation locale</h2>
        <ol className="list-decimal ml-5 mt-3 space-y-2">
          <li>
            Dans le dossier extension, lancez <code>npm ci</code> puis <code>npm run build</code>.
          </li>
          <li>
            Ouvrez <code>chrome://extensions</code> et activez le mode développeur.
          </li>
          <li>
            Cliquez sur « Charger l’extension non empaquetée » et choisissez <code>extension/dist</code>.
          </li>
          <li>Épinglez StageTrack puis cliquez sur « Se connecter » dans l’extension.</li>
        </ol>
      </section>
      <section>
        <h2 className="font-bold">Sessions actives</h2>
        {!devices.data && !devices.error && <div className="skeleton h-12" />}
        {devices.data?.length === 0 && <p className="mt-2">Aucune session active.</p>}
        {devices.data?.map((d) => (
          <div
            key={d.id}
            className="flex items-center justify-between flex-wrap gap-3 mt-4 border-t pt-4 border-slate-200"
          >
            <div>
              Chrome · {d.id.slice(0, 8)}
              <br />
              <small>
                Dernière émission le {new Date(d.createdAt).toLocaleString("fr-FR")}
                <br />
                Expire le {new Date(d.expiresAt).toLocaleString("fr-FR")}
              </small>
            </div>
            <button
              className="secondary"
              disabled={busy}
              onClick={() => confirm("Révoquer cette session ?") && act(d.id)}
            >
              Révoquer
            </button>
          </div>
        ))}
      </section>
    </div>
  );
}
