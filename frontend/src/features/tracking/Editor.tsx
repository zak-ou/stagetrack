"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { api, Payload } from "../../services/session";
import { caption, choices, defaults, fields, Item, Kind, labels, paths, web } from "./model";
import { useOptions } from "./data";

const lengths: Record<string,number> = {
  industry:120, firstName:80, lastName:80, position:120, email:254, phone:40, requiredSkills:2000,
};

export function Editor({kind, item, initial = {}, save, cancel}: {
  kind: Kind; item?: Item; initial?: Record<string,string>;
  save: (result: Item) => void; cancel: () => void;
}) {
  const editing = Boolean(item);
  const start = item ?? initial;
  const [company, setCompany] = useState(start.companyId ?? "");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const application = kind === "applications";
  const parent = application || kind === "offers";
  const companies = useOptions(parent ? "companies?sort=name&direction=asc&archived=all" : "");
  const offers = useOptions(application && company ? "job-offers?archived=all&companyId="+company : "");
  const contacts = useOptions(application && company ? "companies/"+company+"/contacts?sort=lastName" : "");
  const failure = companies?.error || offers?.error || contacts?.error;
  const visible = fields[kind].filter(key => !(editing && key === "status"));
  if (failure) return <p role="alert">{failure} <button onClick={cancel}>Retour</button></p>;
  if (parent && companies && !companies.rows.length) return <div className="panel">
    <p className="mb-4">Ajoutez une entreprise pour continuer.</p>
    <Link href="/companies/new" className="primary">Ajouter une entreprise</Link>
  </div>;

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    setError("");
    const form = new FormData(event.currentTarget);
    const payload: Payload = {};
    for (const field of visible) {
      const value = String(form.get(field) ?? "").trim();
      if (!value && ["title","name","firstName","lastName","companyId"].includes(field))
        return setError("Champ obligatoire : " + labels[field]);
      payload[field] = value || null;
    }
    if (payload.publishedAt && payload.deadline && payload.publishedAt > payload.deadline)
      return setError("La date limite précède la publication.");
    const url = item ? paths[kind]+"/"+item.id : kind === "contacts"
      ? "companies/"+company+"/contacts" : paths[kind];
    setBusy(true);
    try { save(await api<Item>(url, item ? "PATCH" : "POST", payload)); }
    catch (e) { setError((e as Error).message); }
    finally { setBusy(false); }
  }

  function control(key: string) {
    const value = start[key] ?? defaults[key] ?? "";
    const props = { name:key, defaultValue:value, required:["name","title","firstName","lastName"].includes(key) };
    if (key.endsWith("Id")) {
      const isParent = key === "companyId";
      const options = isParent ? companies : key === "jobOfferId" ? offers : contacts;
      return <select key={key + (isParent ? "" : company) + Boolean(options)} name={key} required={isParent}
        disabled={!options || (!isParent && !company)}
        defaultValue={isParent ? company : company === start.companyId ? value : ""}
        onChange={isParent ? e => setCompany(e.target.value) : undefined}>
        <option value="">{!options ? "Chargement…" : isParent ? "Choisir une entreprise" :
          key === "jobOfferId" ? "Candidature spontanée" : "Aucun contact"}</option>
        {options?.rows.map(row => <option key={row.id} value={row.id}>
          {caption(row)}{row.archivedAt ? " · archive" : ""}
        </option>)}
      </select>;
    }
    if (choices[key]) return <select {...props}>{Object.entries(choices[key]).map(([id,text]) =>
      <option key={id} value={id}>{text}</option>)}</select>;
    if (key === "notes" || key === "description") return <textarea {...props} rows={4} maxLength={10000}/>;
    const date = key.endsWith("At") || key === "deadline";
    return <input {...props} type={date ? "date" : web(key) ? "url" : key === "email" ? "email" : key === "phone" ? "tel" : "text"}
      maxLength={web(key) ? 2048 : lengths[key] ?? 180} placeholder={web(key) ? "https://" : undefined}/>;
  }

  return <form method="post" onSubmit={submit} className="panel grid gap-5 sm:grid-cols-2">
    {visible.map(key => <label key={key} className={["notes","description","requiredSkills"].includes(key) ? "sm:col-span-2" : ""}>
      {labels[key]}{control(key)}
    </label>)}
    {error && <p className="sm:col-span-2" role="alert">{error}</p>}
    <div className="flex flex-wrap gap-3 sm:col-span-2">
      <button className="primary" disabled={busy || !companies || !offers || !contacts}>{busy ? "Enregistrement…" : "Enregistrer"}</button>
      <button type="button" className="secondary" disabled={busy} onClick={cancel}>Annuler</button>
    </div>
  </form>;
}
