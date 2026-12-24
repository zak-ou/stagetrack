"use client";

import { FormEvent, useState } from "react";
import { api } from "../../services/session";
import { useData } from "./data";
import { Badge } from "./List";
import { choices, Item } from "./model";

type Entry = {id:string; previousStatus?:string; newStatus:string; notes?:string; changedAt:string; correction:boolean};

export function Progress({item, saved}: {item:Item; saved:()=>void}) {
  const [correction, setCorrection] = useState(false);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const path = "applications/"+item.id;
  const {data, error: loadError} = useData<Entry[]>(path+"/history");
  const allowed: string[] = Array.isArray(item.allowedStatuses) ? item.allowedStatuses : [];
  const options = correction ? Object.keys(choices.status).filter(key=>key !== item.status) : allowed;

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setBusy(true);
    setError("");
    try {
      await api(path+"/status", "PATCH", {
        status: String(form.get("status")), notes: String(form.get("notes") ?? "").trim() || null, correction,
      });
      saved();
    } catch (e) { setError((e as Error).message); }
    finally { setBusy(false); }
  }

  return <div className="grid min-w-0 items-start gap-6 md:grid-cols-2">
    <form method="post" onSubmit={submit} className="panel grid gap-5">
      <h2 className="text-xl font-bold">Changer le statut</h2>
      <label className="flex items-center gap-3">
        <input type="checkbox" className="size-4 accent-teal-700" checked={correction}
          onChange={e => setCorrection(e.target.checked)}/>Corriger une erreur
      </label>
      {options.length ? <>
        <label>Nouveau statut<select key={String(correction)} name="status" required>
          {options.map(code => <option key={code} value={code}>{choices.status[code]}</option>)}
        </select></label>
        <label>{correction ? "Motif de correction" : "Commentaire facultatif"}
          <textarea name="notes" maxLength={2000} required={correction} rows={3}/>
        </label>
        {error && <p role="alert">{error}</p>}
        <button disabled={busy} className="primary">{busy ? "Enregistrement…" : "Mettre à jour le statut"}</button>
      </> : <p>Le suivi est terminé. Vous pouvez encore corriger une erreur.</p>}
    </form>
    <section className="panel">
      <h2 className="mb-6 text-xl font-bold">Historique</h2>
      {loadError && <p role="alert">{loadError}</p>}
      {!data && !loadError && <p>Chargement…</p>}
      <ol className="ml-2 border-l border-slate-200 pl-5">
        {data?.map(entry => <li key={entry.id} className="relative pb-6 last:pb-0">
          <span className="absolute top-2 -left-[26px] size-3 rounded-full bg-teal-600 ring-4 ring-teal-50"/>
          <div className="flex flex-wrap items-center gap-2">
            {entry.previousStatus && <><Badge value={entry.previousStatus}/> → </>}
            <Badge value={entry.newStatus}/>
          </div>
          <p className="mt-2 text-xs text-slate-500">{entry.correction && "Correction · "}
            {new Date(entry.changedAt).toLocaleString("fr-FR")}</p>
          {entry.notes && <p className="mt-2 whitespace-pre-wrap text-sm">{entry.notes}</p>}
        </li>)}
      </ol>
    </section>
  </div>;
}
