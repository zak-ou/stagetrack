"use client";

import Link from "next/link";
import { useState } from "react";
import { api } from "../../services/session";
import { badges, caption, choices, createLabels, date, filters, Item, Kind, labels, Page, paths, sorts, titles } from "./model";
import { useData, useOptions } from "./data";
import { Editor } from "./Editor";

export function Badge({value}: {value: string}) {
  return <span className={"inline-block whitespace-nowrap rounded-full px-3 py-1 text-xs font-bold " + badges[value]}>
    {choices.status[value]}
  </span>;
}

const columns: Record<Kind,string[]> = {
  companies:["industry","location","createdAt"],
  offers:["companyName","employmentType","workMode","deadline"],
  applications:["companyName","status","priority","appliedAt"],
  contacts:["position","email","phone"],
};

export function List({kind, company}: {kind: Kind; company?: string}) {
  const [query, set] = useState<Record<string,string>>({sort:"createdAt",direction:"desc"});
  const [page, go] = useState(0);
  const [revision, refresh] = useState(0);
  const [editor, edit] = useState<Item | null | undefined>();
  const [error, setError] = useState("");
  const contacts = kind === "contacts";
  const size = company ? 5 : 12;
  const route = contacts ? "companies/"+company+"/contacts" : paths[kind];
  const qs = new URLSearchParams({...query, page:String(page), size:String(size)});
  if (company && !contacts) qs.set("companyId",company);
  const {data, error: loadError} = useData<Page>(route + "?" + qs, revision);
  const companies = useOptions(!company && filters[kind].includes("companyId") ? "companies?archived=all&sort=name&direction=asc" : "");
  const update = (field: string, value: string) => { set({...query,[field]:value}); go(0); };
  const Heading = company ? "h2" : "h1";
  const newUrl = "/"+kind+"/new"+(company ? "?companyId="+company : "");
  const shown = columns[kind].filter(key => !(company && key === "companyName"));

  async function remove(item: Item) {
    if (!confirm("Supprimer définitivement le contact " + caption(item) + " ?")) return;
    setError("");
    try {
      await api("contacts/"+item.id, "DELETE");
      if (data?.items.length === 1 && page) go(page-1);
      refresh(n => n+1);
    } catch (e) { setError((e as Error).message); }
  }

  return <section className="grid min-w-0 gap-5">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <Heading className={company ? "text-xl font-bold" : "text-3xl font-bold tracking-tight"}>
        {titles[kind]} {data && <span className="ml-1 rounded-lg bg-slate-200 px-2 py-1 align-middle text-sm text-slate-700">{data.total}</span>}
      </Heading>
      {contacts ? <button className="secondary" onClick={() => {setError(""); edit(null);}}>{createLabels[kind]}</button>
        : <Link className={company ? "secondary" : "primary"} href={newUrl}>+ {createLabels[kind]}</Link>}
    </div>
    {editor !== undefined && <Editor key={editor?.id ?? "new"} kind="contacts" item={editor ?? undefined}
      initial={{companyId:company!}} cancel={() => edit(undefined)} save={() => {edit(undefined); refresh(n=>n+1);}}/>}
    <div className="grid min-w-0 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
      <div className="toolbar flex flex-wrap gap-2 border-b border-slate-100 p-4">
        <input className="min-w-0 grow basis-48" type="search" aria-label={"Rechercher dans "+titles[kind]}
          placeholder="Rechercher…" value={query.q ?? ""} maxLength={200} onChange={e => update("q", e.target.value)}/>
        {filters[kind].filter(k => !(company && k === "companyId")).map(key =>
          <select key={key} aria-label={labels[key]} onChange={e => update(key,e.target.value)}>
            <option value="">{labels[key]} · Tous</option>
            {key === "companyId" ? companies?.rows.map(row => <option key={row.id} value={row.id}>{row.name}</option>)
              : Object.entries(choices[key]).map(([id,text]) => <option key={id} value={id}>{text}</option>)}
          </select>)}
        {!contacts && <select aria-label="Archives" onChange={e => update("archived",e.target.value)}>
          <option value="false">En cours</option><option value="true">Archives</option><option value="all">Tout afficher</option>
        </select>}
        <select aria-label="Trier par" onChange={e => update("sort",e.target.value)}>
          {["createdAt","updatedAt",...sorts[kind]].map(key => <option value={key} key={key}>{labels[key]}</option>)}
        </select>
        <button className="secondary" aria-label="Inverser le tri" onClick={() => update("direction",query.direction === "asc" ? "desc" : "asc")}>
          {query.direction === "asc" ? "↑" : "↓"}
        </button>
      </div>
      {(loadError || error || companies?.error) && <p role="alert">{loadError || error || companies?.error}</p>}
      {!data && !loadError && <p className="p-8 text-slate-500">Chargement…</p>}
      {data && !data.items.length && <div className="px-5 py-10 text-center text-slate-600">
        {query.q || query.archived === "true" || filters[kind].some(k=>query[k]) ? "Aucun résultat. Essayez d’autres filtres." :
          "Aucune fiche pour le moment. Utilisez le bouton d’ajout pour commencer."}
      </div>}
      {data && data.items.length > 0 && <div className="overflow-x-auto">
        <table className="records">
          <thead><tr><th>{contacts ? "Contact" : kind === "companies" ? "Entreprise" : "Poste"}</th>
            {shown.map(k => <th key={k}>{labels[k]}</th>)}<th>Actions</th></tr></thead>
          <tbody>{data.items.map(item => <tr key={item.id}>
            <td>
              {contacts ? <strong>{caption(item)}</strong> :
                <Link className="font-bold text-teal-800 hover:underline" href={"/"+kind+"/"+item.id}>{caption(item)}</Link>}
              {item.archivedAt && <small className="ml-2">Archive</small>}
              {contacts && item.notes && <p className="mt-1 whitespace-pre-wrap text-xs">{item.notes}</p>}
              {contacts && item.linkedInUrl && <a className="block underline" href={item.linkedInUrl} target="_blank" rel="noreferrer">LinkedIn</a>}
            </td>
            {shown.map(k => <td key={k} data-label={labels[k]}>
              {k === "status" ? <Badge value={item.status}/> : k.endsWith("At") || k === "deadline" ? date(item[k]) :
                choices[k]?.[item[k]] || item[k] || "—"}
            </td>)}
            <td>{contacts ? <div className="flex gap-3">
              <button className="text-teal-800" onClick={() => edit(item)}>Modifier</button>
              <button className="text-rose-700" onClick={() => remove(item)}>Supprimer</button>
            </div> : <Link href={"/"+kind+"/"+item.id} className="font-semibold">Ouvrir →</Link>}</td>
          </tr>)}</tbody>
        </table>
      </div>}
      {data && (data.total > size || page > 0) && <div className="flex items-center justify-between gap-2 border-t border-slate-200 p-4 text-sm">
        <button disabled={!page} onClick={()=>go(page-1)}>← Précédent</button>
        <span>{page+1} / {Math.ceil(data.total/size)}</span>
        <button disabled={(page+1)*size >= data.total} onClick={()=>go(page+1)}>Suivant →</button>
      </div>}
    </div>
  </section>;
}
