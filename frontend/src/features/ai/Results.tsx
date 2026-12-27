"use client";
import { useState } from "react";
import { api, privateFile, upload } from "../../services/session";

export const labels: Record<string, string> = {
  JOB_ANALYSIS: "Analyse d’offre",
  CV_ANALYSIS: "Analyse de CV",
  CV_MATCHING: "Comparaison",
  COVER_LETTER: "Lettre de motivation",
  FOLLOW_UP: "Relance",
  APPLICATION_EMAIL: "Email de candidature",
  LINKEDIN_MESSAGE: "Message LinkedIn",
  THANK_YOU_MESSAGE: "Remerciement après entretien",
  SPONTANEOUS: "Candidature spontanée",
  INQUIRY: "Demande d’informations",
  summary: "Résumé",
  technicalSkills: "Compétences techniques",
  softSkills: "Savoir-être",
  technologies: "Technologies",
  experience: "Expériences",
  education: "Formation",
  languages: "Langues",
  missions: "Missions",
  required: "Exigences obligatoires",
  optional: "Exigences facultatives",
  skills: "Compétences",
  projects: "Projets",
  certifications: "Certifications",
  suggestions: "Pistes d’amélioration",
  strengths: "Points forts",
  improvements: "À approfondir",
  question: "Question de simulation",
  technical: "Questions techniques",
  behavioral: "Questions comportementales",
  hr: "Questions RH",
  tips: "Conseils",
  MATCH: "Correspondance",
  MISSING: "Non mentionné",
  UNKNOWN: "Non vérifiable",
};
type Criterion = { requirement: string; evidence: string; status: string };
export type Analysis = {
  id: string;
  type: string;
  createdAt: string;
  jobOfferId?: string;
  documentVersionId?: string;
  result: Record<string, unknown>;
};
export type Draft = { id: string; type: string; content: string; language: string; updatedAt: string };
export function Results({ data }: { data: Record<string, unknown> }) {
  return (
    <div className="grid gap-4">
      {"score" in data && (
        <div className="rounded-2xl bg-slate-950 p-5 text-white">
          <div className="text-3xl font-bold text-teal-200">
            {data.score === null ? "Score indisponible" : String(data.score) + " / 100"}
          </div>
          <p className="text-sm my-2">
            Compatibilité indicative · correspondances sur critères vérifiables. Les critères non vérifiables
            sont exclus.
          </p>
          <p className="text-xs text-slate-300">
            Ce score ne prédit pas le recrutement et ne représente aucun ATS officiel.
          </p>
        </div>
      )}
      {(data.criteria as Criterion[] | undefined)?.map((item, i) => (
        <div key={i} className="rounded-xl bg-slate-50 p-4">
          <div className="text-xs font-bold text-teal-800">{labels[item.status]}</div>
          <strong>{item.requirement}</strong>
          {item.evidence && <p className="text-slate-600">Extrait du CV · {item.evidence}</p>}
        </div>
      ))}
      {Object.entries(data)
        .filter(([k]) => !["criteria", "score"].includes(k))
        .map(([key, value]) => (
          <div key={key}>
            <h3 className="font-bold mb-1">{labels[key] || key}</h3>
            {Array.isArray(value) ? (
              value.length ? (
                <ul className="list-disc pl-5">
                  {value.map((v, i) => (
                    <li key={i}>{String(v)}</li>
                  ))}
                </ul>
              ) : (
                <small>Non renseigné</small>
              )
            ) : (
              <p className="whitespace-pre-wrap">{String(value)}</p>
            )}
          </div>
        ))}
    </div>
  );
}

export function Editor({ draft, refresh }: { draft: Draft; refresh: () => void }) {
  const [content, set] = useState(draft.content),
    [notice, notify] = useState(""),
    [error, fail] = useState(""),
    [busy, wait] = useState(false);
  async function action(kind: "save" | "copy" | "download" | "library") {
    wait(true);
    notify("");
    fail("");
    try {
      if (kind === "copy") {
        await navigator.clipboard.writeText(content);
        notify("Texte copié.");
        return;
      }
      const path = "ai/generations/" + draft.id;
      await api(path, "PATCH", { content });
      refresh();
      if (kind === "save") {
        notify("Modifications enregistrées.");
        return;
      }
      const blob = await privateFile(path + "/export");
      if (kind === "download") {
        const link = document.createElement("a");
        link.href = URL.createObjectURL(blob);
        link.download = "lettre.docx";
        link.click();
        setTimeout(() => URL.revokeObjectURL(link.href), 15000);
        notify("Lettre exportée.");
      } else {
        const form = new FormData();
        form.set("file", blob, "lettre.docx");
        form.set("type", "COVER_LETTER");
        form.set("name", "Lettre de motivation · " + new Date().toLocaleDateString("fr-FR"));
        await upload("documents", form, () => {});
        notify("Lettre ajoutée à vos documents.");
      }
    } catch (e) {
      fail((e as Error).message);
    } finally {
      wait(false);
    }
  }
  return (
    <div className="grid gap-3">
      <label>
        {labels[draft.type]} · {draft.language}
        <textarea rows={14} maxLength={16000} value={content} onChange={(e) => set(e.target.value)} />
      </label>
      <small>
        Relisez et corrigez les faits. L’export et l’ajout aux documents enregistrent vos corrections. Aucun
        envoi automatique.
      </small>
      <fieldset className="flex flex-wrap gap-2" disabled={busy || !content.trim()}>
        <button className="primary" onClick={() => action("save")}>
          Enregistrer les corrections
        </button>
        <button className="secondary" onClick={() => action("copy")}>
          Copier
        </button>
        {draft.type === "COVER_LETTER" && (
          <>
            <button className="secondary" onClick={() => action("download")}>
              Exporter en DOCX
            </button>
            <button className="secondary" onClick={() => action("library")}>
              Valider et ajouter aux documents
            </button>
          </>
        )}
      </fieldset>
      {notice && <p role="status">{notice}</p>}
      {error && <p role="alert">{error}</p>}
    </div>
  );
}
