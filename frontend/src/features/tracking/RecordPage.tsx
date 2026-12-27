"use client";

import {Attachments} from "../documents/Attachments";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { api } from "../../services/session";
import { useData } from "./data";
import { Editor } from "./Editor";
import { Badge, List } from "./List";
import { caption, choices, createLabels, date, fields, Item, Kind, labels, paths, titles, web } from "./model";
import { Progress } from "./Progress";

function Back({kind}: {kind:Kind}) {
  return <Link href={"/"+kind} className="text-sm font-semibold text-teal-800">← {titles[kind]}</Link>;
}

export function NewPage({kind, companyId, offerId}: {kind:Kind; companyId?:string; offerId?:string}) {
  const router = useRouter();
  const {data: offer, error} = useData<Item>(offerId ? "job-offers/"+encodeURIComponent(offerId) : "");
  if (error) return <p role="alert">{error}</p>;
  if (offerId && !offer) return <p>Chargement…</p>;
  return <div className="mx-auto grid max-w-3xl gap-6">
    <Back kind={kind}/>
    <h1>{createLabels[kind]}</h1>
    <Editor kind={kind} initial={offer ? {companyId:offer.companyId,jobOfferId:offer.id,title:offer.title} : {companyId:companyId ?? ""}}
      cancel={() => router.push("/"+kind)} save={result => router.replace("/"+kind+"/"+result.id)}/>
  </div>;
}

function value(item:Item, field:string) {
  const raw = item[field];
  if (!raw) return field === "jobOfferId" ? "Candidature spontanée" : "—";
  if (field === "companyId") return <Link className="underline" href={"/companies/"+raw}>{item.companyName}</Link>;
  if (field === "jobOfferId") return <Link className="underline" href={"/offers/"+raw}>{item.jobOfferTitle}</Link>;
  if (field === "contactId") return item.contactName;
  if (web(field)) return <a href={raw} target="_blank" rel="noreferrer" className="font-medium text-teal-800 underline">{raw} ↗</a>;
  if (field.endsWith("At") || field === "deadline") return date(raw);
  return choices[field]?.[raw] ?? raw;
}

export function RecordPage({kind,id}: {kind:Kind;id:string}) {
  const path = paths[kind]+"/"+encodeURIComponent(id);
  const [revision, reload] = useState(0);
  const [editing, edit] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, notify] = useState("");
  const {data:item, error:loadError} = useData<Item>(path, revision);
  function saved(message:string) {
    setError(""); notify(message); edit(false); reload(n=>n+1);
  }
  if (loadError) return <><Back kind={kind}/><p role="alert">{loadError}</p></>;
  if (!item) return <p>Chargement…</p>;
  if (editing) return <section className="mx-auto grid max-w-3xl gap-5">
    <h1>Modifier la fiche</h1>
    <Editor kind={kind} item={item} cancel={()=>edit(false)} save={()=>saved("Modifications enregistrées.")}/>
  </section>;

  const archived = Boolean(item.archivedAt);
  async function archive() {
    if (!confirm(archived ? "Restaurer cette fiche ?" : "Archiver cette fiche ? Les éléments liés seront conservés.")) return;
    setBusy(true);
    try {
      await api(path+(archived ? "/restore" : ""), archived ? "POST" : "DELETE");
      saved(archived ? "Fiche restaurée." : "Fiche archivée.");
    } catch (e) { setError((e as Error).message); }
    finally { setBusy(false); }
  }
  return <div className="grid min-w-0 gap-7">
    <Back kind={kind}/>
    <div className="flex flex-wrap items-center justify-between gap-4">
      <div className="min-w-0 space-y-2">
        <h1 className="break-words">{caption(item)}</h1>
        {kind === "offers" && item.fromExtension && <small>Enregistrée via l’extension Chrome StageTrack</small>}
        {item.status && <Badge value={item.status}/>}
        {archived && <p>Archive du {date(item.archivedAt)}</p>}
      </div>
      <div className="flex flex-wrap gap-2">
        {kind === "applications" && !archived && <>
          <Link className="primary" href={"/calendar?new=1&type=INTERVIEW&applicationId="+id}>Planifier un entretien</Link>
          <Link className="secondary" href={"/calendar?new=1&type=FOLLOW_UP&applicationId="+id}>Programmer une relance</Link>
        </>}
        {kind === "offers" && item.deadline && !archived &&
          <Link className="secondary" href={"/calendar?new=1&type=APPLICATION_DEADLINE&jobOfferId="+id+"&date="+item.deadline}>Programmer un rappel</Link>}
        {kind === "offers" && <Link className="primary" href={"/applications/new?offerId="+id}>Créer une candidature</Link>}
        <button className="secondary" onClick={()=>edit(true)}>Modifier</button>
        <button className="secondary" disabled={busy} onClick={archive}>{archived ? "Restaurer" : "Archiver"}</button>
      </div>
    </div>
    {error && <p role="alert">{error}</p>}
    {notice && <p role="status">{notice}</p>}
    {kind==="offers" && <div className="flex gap-2 flex-wrap">
      <Link className="secondary" href={"/ai/cv-matching?mode=job-analysis&offer="+id}>Analyser l’offre</Link>
      <Link className="secondary" href={"/ai/cv-matching?offer="+id}>Comparer avec mon CV</Link>
      <Link className="secondary" href={"/ai/generations?offer="+id}>Générer une lettre de motivation</Link>
      <Link className="secondary" href={"/ai/interview-preparation?offer="+id}>Préparer un entretien</Link>
    </div>}
    {kind==="applications" && <div className="flex gap-2 flex-wrap">
      <Link className="secondary" href={"/ai/generations?type=FOLLOW_UP&app="+id}>Générer une relance</Link>
      <Link className="secondary" href={"/ai-assistant?app="+id}>Obtenir des recommandations</Link>
      <Link className="secondary" href={"/ai/interview-preparation?app="+id}>Préparer mon entretien</Link>
    </div>}
    <dl className="panel grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
      {[...fields[kind],"createdAt","updatedAt"].filter(k=>!["title","status","name"].includes(k)).map(k =>
        <div key={k} className={["description","notes"].includes(k) ? "col-span-full" : "min-w-0"}>
          <dt className="mb-1 text-xs font-bold tracking-wide text-slate-500 uppercase">{labels[k]}</dt>
          <dd className="whitespace-pre-wrap">{value(item,k)}</dd>
        </div>)}
    </dl>
    {kind === "companies" && <>
      <List kind="contacts" company={id}/>
      <List kind="offers" company={id}/>
      <List kind="applications" company={id}/>
    </>}
    {kind === "applications" && <Progress item={item} saved={()=>saved("Statut mis à jour.")}/>}
    {kind === "applications" && <Attachments app={id} archived={!!archived}/>}
  </div>;
}
