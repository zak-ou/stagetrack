"use client";
import Link from "next/link";
import { useState } from "react";
import { api, Payload } from "../../services/session";
import { useData, useOptions } from "../tracking/data";
import { Version } from "../documents/Files";
import { labels, Results, Editor, Analysis, Draft } from "./Results";

const routes = {
  chat: ["Assistant IA", "/ai-assistant"],
  analysis: ["Analyses et comparaison", "/ai/cv-matching"],
  generate: ["Lettres et messages", "/ai/generations"],
  interview: ["Préparer un entretien", "/ai/interview-preparation"],
};
const kinds = [
  "COVER_LETTER",
  "APPLICATION_EMAIL",
  "FOLLOW_UP",
  "LINKEDIN_MESSAGE",
  "THANK_YOU_MESSAGE",
  "SPONTANEOUS",
  "INQUIRY",
];
type Mode = keyof typeof routes;
type Thread = { id: string; title: string; updatedAt: string };
type View = { conversation: Thread; messages: { id: string; role: string; content: string }[] };
type Usage = { provider: string; model: string; used: number; limit: number };
type Props = { mode: Mode; params: Record<string, string> };

export function Workspace({ mode, params }: Props) {
  const chat = mode === "chat",
    interview = mode === "interview",
    analysis = mode === "analysis",
    generate = mode === "generate";
  const [task, analyze] = useState(
    ["job-analysis", "cv-analysis"].includes(params.mode) ? params.mode : "cv-matching",
  );
  const [kind, changeKind] = useState(kinds.includes(params.type) ? params.type : "COVER_LETTER");
  const [offer, pickOffer] = useState(params.offer || ""),
    [app, pickApp] = useState(params.app || "");
  const [doc, pickDoc] = useState(params.doc || ""),
    [version, pickVersion] = useState(params.version || "");
  const [consent, agree] = useState(false);
  const [tone, setTone] = useState("PROFESSIONAL"),
    [language, lang] = useState("FR");
  const [difficulty, level] = useState("INTERMEDIATE"),
    [category, categorySet] = useState("MIXED");
  const [question, ask] = useState(chat && params.app ? "Comment améliorer ma candidature ?" : "");
  const [busy, wait] = useState(false),
    [error, fail] = useState(""),
    [revision, reload] = useState(0);
  const [report, show] = useState<Analysis>(),
    [draft, edit] = useState<Draft>(),
    [thread, open] = useState<View>();
  const usage = useData<Usage>("ai/usage", revision);
  const endpoint = analysis
    ? "analyses"
    : generate
      ? "generations"
      : interview
        ? "interviews"
        : "conversations";
  const history = useData<(Analysis | Draft | Thread)[]>("ai/" + endpoint, revision);
  const offers = useOptions(analysis && task === "cv-analysis" ? "" : "job-offers?sort=title&direction=asc");
  const apps = useOptions(analysis ? "" : "applications?sort=createdAt");
  const cvAllowed = !interview && (!analysis || task !== "job-analysis");
  const docs = useOptions(cvAllowed ? "documents?type=CV&sort=name" : "");
  const versions = useData<Version[]>(
    doc && cvAllowed ? "documents/" + encodeURIComponent(doc) + "/versions" : "",
  );
  const needCV = (analysis && task !== "job-analysis") || (generate && kind === "COVER_LETTER");
  const needsOffer =
    (analysis && task !== "cv-analysis") || interview || (generate && kind === "COVER_LETTER");
  const selectedVersion = versions.data?.find((v) => v.id === report?.documentVersionId);
  const current = analysis ? report?.id : generate ? draft?.id : thread?.conversation.id;
  const canSend =
    (!needsOffer || !!offer || !!app) &&
    (!needCV || !!version) &&
    (!cvAllowed || !doc || (!!version && consent));
  const refresh = () => reload((r) => r + 1);
  async function run(action: () => Promise<void>) {
    fail("");
    wait(true);
    try {
      await action();
    } catch (e) {
      fail((e as Error).message);
    } finally {
      wait(false);
      refresh();
    }
  }
  function source(): Payload {
    const data: Payload = {};
    if (offer && (!analysis || task !== "cv-analysis")) data.jobOfferId = offer;
    if (app && !analysis) data.applicationId = app;
    if (cvAllowed && version) {
      data.documentVersionId = version;
      data.consent = consent;
    }
    return data;
  }
  async function submit() {
    const data = source();
    if (analysis) show(await api<Analysis>("ai/" + task, "POST", data));
    if (generate) {
      const letter = kind === "COVER_LETTER";
      edit(
        await api<Draft>("ai/generate/" + (letter ? "cover-letter" : "message"), "POST", {
          ...data,
          language,
          tone,
          question,
          ...(!letter ? { type: kind } : {}),
        }),
      );
    }
    if (interview) {
      open(await api<View>("ai/interviews", "POST", { ...data, difficulty, category }));
      ask("");
    }
  }
  async function send() {
    let id = thread?.conversation.id;
    if (!id) {
      const created = await api<View>("ai/conversations", "POST", { title: question.trim().slice(0, 100) });
      open(created);
      id = created.conversation.id;
    }
    const next = await api<View>("ai/" + endpoint + "/" + id + (chat ? "/messages" : "/answer"), "POST", {
      ...(chat ? source() : {}),
      question,
    });
    open(next);
    ask("");
  }
  async function select(item: Analysis | Draft | Thread) {
    if ("result" in item) show(item);
    else if ("content" in item) edit(item);
    else {
      open(await api<View>("ai/" + endpoint + "/" + item.id));
      ask("");
    }
  }
  async function remove(id: string) {
    if (!confirm("Supprimer définitivement cet élément de votre historique ?")) return;
    await api("ai/" + endpoint + "/" + id, "DELETE");
    if (id === current) {
      open(undefined);
      show(undefined);
      edit(undefined);
    }
  }
  const problem =
    error || offers?.error || apps?.error || docs?.error || versions.error || history.error || usage.error;
  const messages = thread?.messages || [];
  return (
    <div className="grid min-w-0 gap-5">
      <header className="flex flex-wrap gap-4 items-center justify-between">
        <h1>{routes[mode][0]}</h1>
        {usage.data && (
          <small className="rounded-full bg-slate-200 px-4 py-2">
            {usage.data.provider} · {usage.data.model} · {usage.data.used}/{usage.data.limit} aujourd’hui
          </small>
        )}
      </header>
      <nav aria-label="Outils IA" className="flex gap-2 flex-wrap">
        {Object.entries(routes).map(([key, [label, url]]) => (
          <Link key={key} className={mode === key ? "primary" : "secondary"} href={url}>
            {label}
          </Link>
        ))}
      </nav>
      <div className="grid gap-5 items-start lg:grid-cols-[330px_minmax(0,1fr)]">
        <div className="grid gap-4 min-w-0">
          <fieldset className="panel grid gap-4" disabled={busy}>
            <h2 className="text-lg font-semibold">
              {interview ? "Nouvelle simulation" : chat ? "Contexte facultatif" : "Sources et préférences"}
            </h2>
            {analysis && (
              <label>
                Analyse
                <select
                  value={task}
                  onChange={(e) => {
                    analyze(e.target.value);
                    agree(false);
                    show(undefined);
                  }}
                >
                  <option value="cv-matching">Comparer un CV à une offre</option>
                  <option value="job-analysis">Analyser une offre</option>
                  <option value="cv-analysis">Analyser un CV</option>
                </select>
              </label>
            )}
            {generate && (
              <label>
                Modèle
                <select value={kind} onChange={(e) => changeKind(e.target.value)}>
                  {kinds.map((k) => (
                    <option key={k} value={k}>
                      {labels[k]}
                    </option>
                  ))}
                </select>
              </label>
            )}
            {(!analysis || task !== "cv-analysis") && (
              <label>
                Offre
                <select
                  value={offer}
                  onChange={(e) => {
                    pickOffer(e.target.value);
                    pickApp("");
                  }}
                >
                  <option value="">Choisir une offre</option>
                  {offers?.rows.map((o) => (
                    <option key={o.id} value={o.id}>
                      {o.title} · {o.companyName}
                    </option>
                  ))}
                </select>
              </label>
            )}
            {!analysis && (
              <label>
                Candidature
                <select
                  value={app}
                  onChange={(e) => {
                    pickApp(e.target.value);
                    pickOffer("");
                  }}
                >
                  <option value="">Choisir une candidature</option>
                  {apps?.rows.map((o) => (
                    <option key={o.id} value={o.id}>
                      {o.title} · {o.companyName}
                    </option>
                  ))}
                </select>
              </label>
            )}
            {cvAllowed && (
              <>
                <label>
                  CV {needCV ? "requis" : "facultatif"}
                  <select
                    value={doc}
                    onChange={(e) => {
                      pickDoc(e.target.value);
                      pickVersion("");
                      agree(false);
                    }}
                  >
                    <option value="">Aucun CV</option>
                    {docs?.rows.map((o) => (
                      <option key={o.id} value={o.id}>
                        {o.name}
                      </option>
                    ))}
                  </select>
                </label>
                {docs && docs.rows.length === 0 && (
                  <Link className="text-teal-800 underline" href="/documents/new">
                    Importer un CV
                  </Link>
                )}
                {doc && (
                  <label>
                    Version du CV
                    <select
                      value={version}
                      onChange={(e) => {
                        pickVersion(e.target.value);
                        agree(false);
                      }}
                    >
                      <option value="">Sélectionner une version</option>
                      {versions.data?.map((v) => (
                        <option key={v.id} value={v.id}>
                          v{v.versionNumber} · {v.originalFileName}
                        </option>
                      ))}
                    </select>
                  </label>
                )}
                {version && (
                  <label className="flex gap-2 items-start rounded-lg bg-amber-50 p-3 text-xs">
                    <input
                      className="size-4 shrink-0"
                      type="checkbox"
                      checked={consent}
                      onChange={(e) => agree(e.target.checked)}
                    />
                    J’autorise l’envoi du texte de ce CV à {usage.data?.provider || "l’IA configurée"},
                    potentiellement externe, pour mes demandes avec cette version. Des données personnelles
                    peuvent subsister.
                  </label>
                )}
              </>
            )}
            {generate && (
              <>
                <label>
                  Langue
                  <select value={language} onChange={(e) => lang(e.target.value)}>
                    <option value="FR">Français</option>
                    <option value="EN">Anglais</option>
                  </select>
                </label>
                <label>
                  Ton
                  <select value={tone} onChange={(e) => setTone(e.target.value)}>
                    <option value="PROFESSIONAL">Professionnel</option>
                    <option value="FORMAL">Formel</option>
                    <option value="FRIENDLY">Chaleureux</option>
                    <option value="DIRECT">Direct</option>
                  </select>
                </label>
                <label>
                  Précisions
                  <textarea
                    maxLength={3000}
                    value={question}
                    placeholder="Destinataire, contexte, points à souligner…"
                    onChange={(e) => ask(e.target.value)}
                  />
                </label>
              </>
            )}
            {interview && (
              <>
                <label>
                  Niveau
                  <select value={difficulty} onChange={(e) => level(e.target.value)}>
                    <option value="JUNIOR">Junior</option>
                    <option value="INTERMEDIATE">Intermédiaire</option>
                    <option value="SENIOR">Senior</option>
                  </select>
                </label>
                <label>
                  Type d’entretien
                  <select value={category} onChange={(e) => categorySet(e.target.value)}>
                    <option value="MIXED">Mixte</option>
                    <option value="TECHNICAL">Technique</option>
                    <option value="HR">RH</option>
                    <option value="BEHAVIORAL">Comportemental</option>
                  </select>
                </label>
              </>
            )}
            {!chat && (
              <button disabled={!canSend} className="primary" onClick={() => run(submit)}>
                {analysis
                  ? "Lancer l’analyse"
                  : interview
                    ? "Démarrer la simulation"
                    : draft
                      ? "Générer une nouvelle version"
                      : "Générer le texte"}
              </button>
            )}
            {chat && (
              <button
                className="secondary"
                onClick={() => {
                  open(undefined);
                  ask("");
                  agree(false);
                }}
              >
                Nouvelle discussion
              </button>
            )}
          </fieldset>
          <div className="panel grid gap-3 max-h-44 lg:max-h-96 overflow-auto">
            <h2 className="font-bold">Historique</h2>
            {history.data?.length === 0 && <small>Aucun résultat enregistré.</small>}
            {history.data?.map((item) => (
              <div key={item.id} className="flex items-center gap-2 border-t border-slate-100 pt-2">
                <button
                  disabled={busy}
                  className="min-w-0 flex-1 text-left text-sm aria-pressed:font-bold text-teal-900"
                  aria-pressed={item.id === current}
                  onClick={() => run(() => select(item))}
                >
                  {"title" in item ? item.title : labels[item.type]}
                  <br />
                  <small>
                    {new Date("createdAt" in item ? item.createdAt : item.updatedAt).toLocaleString("fr-FR")}
                  </small>
                </button>
                <button
                  disabled={busy}
                  className="text-xs text-rose-800"
                  onClick={() => run(() => remove(item.id))}
                >
                  Supprimer
                </button>
              </div>
            ))}
          </div>
        </div>
        <section className="panel grid gap-5 min-w-0">
          {problem && <p role="alert">{problem}</p>}
          <small>
            Vérifiez les réponses de l’IA. Vos échanges et résultats sont conservés dans votre historique
            privé. Évitez les informations sensibles.
          </small>
          {analysis &&
            (report ? (
              <>
                <h2 className="text-xl font-bold">{labels[report.type]}</h2>
                <p className="text-sm text-teal-900">
                  {offers?.rows.find((o) => o.id === report.jobOfferId)?.title}{" "}
                  {report.documentVersionId &&
                    (selectedVersion
                      ? " · " + selectedVersion.originalFileName + " v" + selectedVersion.versionNumber
                      : " · CV " + report.documentVersionId.slice(0, 8))}
                </p>
                <Results data={report.result} />
              </>
            ) : (
              <p>
                Choisissez une analyse et ses sources. Les critères de comparaison seront accompagnés des
                extraits du CV.
              </p>
            ))}
          {generate &&
            (draft ? (
              <Editor key={draft.id} draft={draft} refresh={refresh} />
            ) : (
              <p>
                Préparez un brouillon à partir de vos informations. Vous pourrez le modifier avant de le
                copier ou de l’exporter.
              </p>
            ))}
          {chat && !thread && (
            <>
              <h2 className="font-bold text-xl">Par quoi commencer ?</h2>
              {[
                "Quelles candidatures dois-je relancer ?",
                "Quels entretiens dois-je préparer ?",
                "Quel CV correspond le mieux à cette offre ?",
                "Quelles compétences me manquent pour cette offre ?",
              ].map((q) => (
                <button key={q} className="secondary text-left" onClick={() => ask(q)}>
                  {q}
                </button>
              ))}
            </>
          )}
          {interview && !thread && (
            <p>
              Choisissez un poste et un niveau. Vous recevrez des questions et des conseils, puis un retour
              après chaque réponse. Retrouvez vos simulations dans l’historique.
            </p>
          )}
          {thread && <h2 className="font-bold text-xl">{thread.conversation.title}</h2>}
          {messages.map((m) => (
            <article
              key={m.id}
              className={"rounded-xl p-4 " + (m.role === "USER" ? "bg-teal-50 ml-5" : "bg-slate-50 mr-5")}
            >
              <div className="mb-2 text-xs font-bold text-teal-900">
                {m.role === "USER" ? "Vous" : "StageTrack"}
              </div>
              {interview && m.role === "ASSISTANT" ? (
                <Results data={JSON.parse(m.content)} />
              ) : (
                <p className="whitespace-pre-wrap">{m.content}</p>
              )}
              {!interview && m.role === "ASSISTANT" && (
                <details className="mt-3">
                  <summary className="text-teal-800 cursor-pointer">Modifier et copier</summary>
                  <Copy text={m.content} />
                </details>
              )}
            </article>
          ))}
          {busy && <p role="status">Traitement en cours…</p>}
          {(chat || (interview && thread)) && (
            <form
              className="grid gap-2"
              onSubmit={(e) => {
                e.preventDefault();
                void run(send);
              }}
            >
              <label>
                {chat ? "Votre question" : "Votre réponse"}
                <textarea
                  required
                  rows={3}
                  maxLength={3000}
                  value={question}
                  onChange={(e) => ask(e.target.value)}
                />
              </label>
              <button className="primary" disabled={busy || !question.trim() || (chat && !canSend)}>
                {chat ? "Envoyer" : "Analyser ma réponse"}
              </button>
            </form>
          )}
        </section>
      </div>
    </div>
  );
}

function Copy({ text }: { text: string }) {
  const [value, set] = useState(text),
    [notice, info] = useState("");
  return (
    <>
      <textarea rows={5} value={value} onChange={(e) => set(e.target.value)} />
      <button
        className="secondary"
        onClick={() =>
          navigator.clipboard
            .writeText(value)
            .then(() => info("Copié"))
            .catch(() => info("Copie indisponible"))
        }
      >
        Copier
      </button>{" "}
      {notice}
    </>
  );
}
