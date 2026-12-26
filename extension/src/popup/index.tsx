import { useEffect, useState } from "react";
import { createRoot } from "react-dom/client";
import { blank, limits, type Job, type Result } from "../types/job";
import { WEB } from "../services/api";
import "./style.css";

const choices = {
  employmentType: {
    "": "Non renseigné",
    INTERNSHIP: "Stage",
    FULL_TIME: "Temps plein",
    PART_TIME: "Temps partiel",
    APPRENTICESHIP: "Alternance",
    FREELANCE: "Freelance",
    OTHER: "Autre",
  },
  workMode: {
    "": "Non renseigné",
    REMOTE: "À distance",
    HYBRID: "Hybride",
    ONSITE: "Sur site",
    UNSPECIFIED: "Non précisé",
  },
  source: { OTHER: "Autre", INDEED: "Indeed", LINKEDIN: "LinkedIn", COMPANY_WEBSITE: "Site entreprise" },
};
function Popup() {
  const [connected, session] = useState(false),
    [busy, wait] = useState(true),
    [error, fail] = useState(""),
    [hint, info] = useState("");
  const [job, set] = useState<Job>({ ...blank, source: "OTHER" });
  const [result, display] = useState<Result>(),
    [draft, apply] = useState(false);
  const [requestId, renew] = useState(() => crypto.randomUUID());
  async function send<T>(type: string, body: object = {}): Promise<T> {
    const reply = await chrome.runtime.sendMessage({ type, ...body });
    if (!reply?.ok) {
      if (reply?.expired) session(false);
      throw Error(reply?.error || "Extension indisponible.");
    }
    return reply.value;
  }
  async function run(task: () => Promise<void>) {
    fail("");
    wait(true);
    try {
      await task();
    } catch (e) {
      fail((e as Error).message);
    } finally {
      wait(false);
    }
  }
  async function detect() {
    const data = await send<Job | null>("detect");
    set(data || { ...blank, source: "OTHER" });
    display(undefined);
    renew(crypto.randomUUID());
    info(
      !data
        ? "Page incompatible. Saisissez l’offre manuellement."
        : !data.title && !data.company
          ? "Aucune offre détectée. Saisie manuelle disponible."
          : "Vérifiez les informations avant l’enregistrement.",
    );
  }
  useEffect(() => {
    void run(async () => {
      const active = await send<boolean>("session");
      session(active);
      if (active) await detect();
    });
  }, []);
  function field(key: keyof Job, label: string, type = "text") {
    const props = {
      name: key,
      value: job[key],
      required: ["title", "company", "sourceUrl"].includes(key),
      onChange: (e: { target: { value: string } }) => {
        set({ ...job, [key]: e.target.value });
        display(undefined);
        renew(crypto.randomUUID());
      },
    };
    return (
      <label>
        {label}
        {key in choices ? (
          <select {...props}>
            {Object.entries(choices[key as keyof typeof choices]).map(([k, v]) => (
              <option key={k} value={k}>
                {v}
              </option>
            ))}
          </select>
        ) : key === "description" ? (
          <textarea {...props} rows={3} maxLength={limits[key]} />
        ) : (
          <input {...props} type={type} maxLength={limits[key]} />
        )}
      </label>
    );
  }
  function save(createApplication: boolean, decision?: "update" | "distinct" | "check") {
    void run(async () => {
      apply(createApplication);
      const data = {
        job,
        requestId,
        createApplication,
        updateId: decision === "update" ? result?.offerId : undefined,
        distinct: decision === "distinct",
      };
      const response = await send<Result>(decision === "check" ? "check" : "save", data);
      if (response.match === "NONE") {
        info("Aucun doublon détecté.");
        display(undefined);
      } else {
        display(response);
        window.scrollTo(0, 0);
      }
    });
  }
  const offer = (
    <a className="secondary" target="_blank" rel="noreferrer" href={WEB + "/offers/" + result?.offerId}>
      Voir l’offre dans StageTrack ↗
    </a>
  );
  return (
    <>
      <header className="bg-slate-950 text-white flex items-center gap-2 p-4">
        <img src="/icons/48.png" width="32" height="32" className="rounded-lg" alt="" />
        <b className="text-lg tracking-tight">StageTrack</b>
        {connected && <span className="ml-auto text-xs text-teal-200">● Connecté</span>}
      </header>
      <main className="grid p-4 gap-3">
        {busy && <p role="status">Chargement…</p>}
        {error && (
          <p role="alert" className="bg-rose-50 text-rose-900 rounded-xl p-3">
            {error}
          </p>
        )}
        {!connected && !busy ? (
          <section className="grid gap-4 py-4">
            <h1 className="text-2xl font-bold tracking-tight">Gardez une offre à portée de main.</h1>
            <p>
              Connectez votre compte, puis ouvrez StageTrack sur la page de l’offre pour la vérifier et
              l’enregistrer.
            </p>
            <button
              className="action"
              onClick={() =>
                run(async () => {
                  await send("connect");
                  window.close();
                })
              }
            >
              Se connecter
            </button>
          </section>
        ) : connected && result?.match === "SAVED" ? (
          <section className="grid gap-3 py-4">
            <h1 className="text-xl font-bold text-teal-800">Offre enregistrée</h1>
            <p className="break-words">
              {job.title} · {job.company}
            </p>
            {offer}
            {result.applicationId && (
              <a
                target="_blank"
                rel="noreferrer"
                className="action"
                href={WEB + "/applications/" + result.applicationId}
              >
                Consulter la candidature ↗
              </a>
            )}
          </section>
        ) : (
          connected && (
            <form
              className="grid gap-3"
              onSubmit={(e) => {
                e.preventDefault();
                save((e.nativeEvent as SubmitEvent).submitter?.id === "draft");
              }}
            >
              {result && (
                <aside className="grid gap-2 bg-amber-50 border border-amber-200 rounded-xl p-3">
                  <strong>
                    {result.match === "EXACT"
                      ? "Offre déjà enregistrée"
                      : "Doublon possible · même entreprise et même poste"}
                  </strong>
                  {offer}
                  <button
                    type="button"
                    className="secondary"
                    disabled={busy}
                    onClick={() => {
                      if (confirm("Mettre à jour les champs renseignés de cette offre ?"))
                        save(draft, "update");
                    }}
                  >
                    Mettre à jour{draft ? " et préparer la candidature" : ""}
                  </button>
                  {result.match === "POSSIBLE" && (
                    <button
                      type="button"
                      className="secondary"
                      disabled={busy}
                      onClick={() => save(draft, "distinct")}
                    >
                      Enregistrer séparément
                    </button>
                  )}
                </aside>
              )}
              <div>
                <h1 className="text-xl font-bold tracking-tight">Ajouter une offre</h1>
                <p className="text-xs text-slate-600 mt-1">{hint}</p>
              </div>
              <fieldset disabled={busy} className="grid gap-3 min-w-0">
                {field("title", "Intitulé du poste *")}
                {field("company", "Entreprise *")}
                <div className="grid grid-cols-2 gap-2">
                  {field("location", "Localisation")}
                  {field("employmentType", "Contrat")}
                </div>
                {field("sourceUrl", "Lien de l’offre *", "url")}
                <details>
                  <summary className="font-semibold text-teal-800">Description, compétences et dates</summary>
                  <div className="grid gap-3 mt-2">
                    {field("description", "Description")}
                    {field("requiredSkills", "Compétences")}
                    <div className="grid grid-cols-2 gap-2">
                      {field("source", "Source")}
                      {field("workMode", "Mode de travail")}
                      {field("publishedAt", "Publication", "date")}
                      {field("deadline", "Date limite", "date")}
                    </div>
                  </div>
                </details>
                <button
                  type="button"
                  className="text-teal-800 font-semibold"
                  onClick={(e) => {
                    if (e.currentTarget.form?.reportValidity()) save(false, "check");
                  }}
                >
                  Vérifier les doublons
                </button>
                <button className="action">Enregistrer l’offre</button>
                <button id="draft" className="secondary">
                  Enregistrer et créer une candidature
                </button>
                <small className="text-center text-slate-600">
                  Brouillon uniquement. Aucun envoi au recruteur.
                </small>
              </fieldset>
            </form>
          )
        )}
        <footer className="flex justify-between border-t border-slate-200 pt-3 text-xs">
          <a target="_blank" rel="noreferrer" href={WEB + "/dashboard"}>
            Ouvrir StageTrack ↗
          </a>
          {connected && (
            <button
              disabled={busy}
              onClick={() =>
                run(async () => {
                  await send("logout");
                  session(false);
                  display(undefined);
                  set(blank);
                })
              }
            >
              Déconnexion
            </button>
          )}
        </footer>
      </main>
    </>
  );
}
createRoot(document.getElementById("root")!).render(<Popup />);
