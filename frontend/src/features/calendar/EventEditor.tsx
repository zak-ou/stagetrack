"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { FormEvent, useState } from "react";
import { api } from "../../services/session";
import { useData, useOptions } from "../tracking/data";
import { EventData, addDays, kinds, localDateTime, states, zone } from "./model";
import { ReminderList } from "./ReminderControls";

type Draft = {id?:string; applicationId?:string; jobOfferId?:string; type?:string; date?:string};
type Alert = {channel:string; time:string; minutes:string};

export function EventEditor({draft}: {draft:Draft}) {
  const {data:event,error} = useData<EventData>(draft.id ? "events/"+encodeURIComponent(draft.id) : "");
  const apps = useOptions("applications?archived=all");
  const jobs = useOptions("job-offers?archived=all");
  const pref = useData<{emailEnabled:boolean}>("notifications/preferences");
  const failure = error || apps?.error || jobs?.error || pref.error;
  if (failure) return <p role="alert">{failure} <Link href="/calendar">Retour au calendrier</Link></p>;
  if (!apps || !jobs || !pref.data || (draft.id && !event)) return <div className="skeleton h-96"/>;
  return <Form key={event?.updatedAt ?? "new"} draft={draft} event={event} apps={apps.rows} jobs={jobs.rows}
    email={pref.data.emailEnabled}/>;
}

type Ref = import("../tracking/model").Item;
function Form({draft,event,apps,jobs,email}: {
  draft:Draft;event?:EventData & {updatedAt?:string}; apps:Ref[]; jobs:Ref[]; email:boolean;
}) {
  const router = useRouter();
  const [type,setType] = useState(event?.type ?? draft.type ?? "PERSONAL");
  const [appId,setApp] = useState(event?.applicationId ?? draft.applicationId ?? "");
  const [jobId,setJob] = useState(event?.jobOfferId ?? draft.jobOfferId ?? "");
  const application = apps.find(a=>a.id===appId);
  const job = jobs.find(j=>j.id===jobId);
  const [allDay,setDay] = useState(event?.allDay ?? false);
  const [mode,setMode] = useState(event?.mode ?? "VIDEO");
  const [busy,setBusy] = useState(false);
  const [error,fail] = useState("");
  const [alerts,setAlerts] = useState<Alert[]>([]);
  const closed = event && event.status!=="SCHEDULED";

  function suggested(kind:string, id:string) {
    const sent = apps.find(a=>a.id===id)?.appliedAt;
    if (kind==="FOLLOW_UP" && sent) return localDateTime(addDays(new Date(sent+"T09:00"),7));
    if (draft.date && /^\d{4}-\d{2}-\d{2}$/.test(draft.date)) return draft.date+"T09:00";
    return localDateTime(addDays(new Date(),kind==="FOLLOW_UP"?7:1));
  }
  const [start,setStart] = useState(event?localDateTime(new Date(event.startAt)):suggested(type,appId));
  const minutes = event ? Math.round((Date.parse(event.endAt)-Date.parse(event.startAt))/60000) : type==="FOLLOW_UP"?15:60;
  const [duration,setDuration] = useState(minutes);
  const [days,setDays] = useState(Math.max(1,Math.round(minutes/1440)));

  function modify(index:number, patch:Partial<Alert>) {
    setAlerts(rows=>rows.map((r,i)=>i===index?{...r,...patch}:r));
  }

  async function status(next:string) {
    if (!event || !confirm(next==="DELETE"?"Supprimer cet événement et annuler ses rappels ?":
        "Confirmer cette action et annuler les rappels en attente ?")) return;
    setBusy(true);
    try {
      if (next==="DELETE") await api("events/"+event.id,"DELETE");
      else await api("events/"+event.id+"/status","PATCH",{status:next});
      router.replace("/calendar?done="+next+"&date="+start.slice(0,10));
    } catch(e) { fail((e as Error).message); setBusy(false); }
  }

  async function save(e:FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (busy) return;
    const form = new FormData(e.currentTarget);
    const value = (key:string)=>String(form.get(key)??"").trim()||null;
    const begin = new Date(allDay?start.slice(0,10)+"T00:00":start);
    if (isNaN(begin.getTime()) || (!allDay && localDateTime(begin)!==start))
      return fail("Heure locale invalide. Vérifiez le changement d’heure.");
    const end = allDay?addDays(begin,days):new Date(begin.getTime()+duration*60000);
    setBusy(true);
    fail("");
    try {
      const reminders = alerts.map(a=>({channel:a.channel,remindAt:(a.minutes==="custom"?
        new Date(a.time):new Date(begin.getTime()-Number(a.minutes)*60000)).toISOString()}));
      const saved = await api<EventData>(event?"events/"+event.id:"events",event?"PATCH":"POST",{
        title:value("title"),description:value("description"),location:value("location"),meetingUrl:value("meetingUrl"),
        type,allDay,startAt:begin.toISOString(),endAt:end.toISOString(),applicationId:appId||null,jobOfferId:jobId||null,
        interviewType:value("interviewType"),mode:type==="INTERVIEW"?mode:null,reminders,
      });
      let done="saved";
      if (type==="INTERVIEW" && appId && (!event || event.applicationId!==appId || event.type!==type)) {
        try {
          const app = await api<{allowedStatuses:string[];status:string}>("applications/"+appId);
          if (app.allowedStatuses.includes("INTERVIEW")) {
            if (confirm("Entretien enregistré. Passer aussi la candidature au statut Entretien ?"))
              await api("applications/"+appId+"/status","PATCH",{status:"INTERVIEW"});
          } else if (app.status!=="INTERVIEW") done="unchanged";
        } catch { done="unchanged"; }
      }
      router.replace("/calendar?done="+done+"&date="+localDateTime(new Date(saved.startAt)).slice(0,10));
    } catch(e) { fail((e as Error).message); setBusy(false); }
  }

  return <div className="mx-auto grid max-w-4xl gap-5">
    <Link href="/calendar" className="text-sm font-bold text-teal-800">← Calendrier</Link>
    <h1>{event ? event.title : "Nouvel événement"}</h1>
    <div className="flex flex-wrap items-center gap-4 text-sm">
      {event && <strong>{states[event.status]}</strong>}
      <span>Heure locale · {zone()}</span>
      {appId && <Link className="underline" href={"/applications/"+appId}>Voir la candidature</Link>}
      {jobId && <Link className="underline" href={"/offers/"+jobId}>Voir l’offre</Link>}
      {event?.meetingUrl && <a className="primary" href={event.meetingUrl} rel="noreferrer" target="_blank">Rejoindre la réunion</a>}
    </div>
    <form onSubmit={save} method="post" className="panel">
      <fieldset disabled={busy || closed} className="grid min-w-0 gap-5 md:grid-cols-2">
        <label>Type d’événement<select value={type} onChange={e=>{
          setType(e.target.value);
          if (!event) setStart(suggested(e.target.value,appId));
        }}>{Object.entries(kinds).map(([k,v])=><option key={k} value={k}>{v}</option>)}</select></label>
        <label>Titre<input name="title" required maxLength={180} defaultValue={event?.title ??
          (application||job ? kinds[type]+" · "+(application??job)?.title : "")}/></label>
        <label>Candidature<select value={appId} onChange={e=>{
          setApp(e.target.value);setJob("");
          if (!event && type==="FOLLOW_UP") setStart(suggested(type,e.target.value));
        }}><option value="">Aucune</option>{apps.map(a=><option key={a.id} value={a.id}>{a.title} · {a.companyName}</option>)}</select></label>
        <label>Offre<select value={jobId} onChange={e=>setJob(e.target.value)}><option value="">Aucune</option>
          {jobs.filter(j=>!application || (application.jobOfferId ? application.jobOfferId===j.id : application.companyId===j.companyId))
            .map(j=><option key={j.id} value={j.id}>{j.title} · {j.companyName}</option>)}</select></label>
        <label>Début<input name="startAt" required type={allDay?"date":"datetime-local"} value={allDay?start.slice(0,10):start}
          onChange={e=>setStart(e.target.value+(allDay?"T00:00":""))}/></label>
        <label>Durée ({allDay?"jours":"minutes"})<input name="duration" required min={1} type="number" value={(allDay?days:duration)||""}
          onChange={e=>allDay?setDays(+e.target.value):setDuration(+e.target.value)}/></label>
        <label className="flex items-center gap-3 md:col-span-2"><input className="size-4" type="checkbox" checked={allDay}
          onChange={e=>setDay(e.target.checked)}/>Toute la journée</label>
        {type==="INTERVIEW" && <>
          <label>Type d’entretien<select name="interviewType" defaultValue={event?.interviewType ?? "TECHNICAL"}>
            <option value="TECHNICAL">Technique</option><option value="HR">RH</option><option value="OTHER">Autre</option>
          </select></label>
          <label>Mode<select value={mode} onChange={e=>setMode(e.target.value)}>
            <option value="VIDEO">Visioconférence</option><option value="PHONE">Téléphone</option><option value="ONSITE">Présentiel</option>
          </select></label>
        </>}
        <label>Lieu ou téléphone<input name="location" maxLength={300} defaultValue={event?.location??""}/></label>
        <label>Lien de réunion<input name="meetingUrl" maxLength={2048} type="url" placeholder="https://" defaultValue={event?.meetingUrl??""}/></label>
        <label className="md:col-span-2">Informations complémentaires<textarea name="description" rows={3} maxLength={5000} defaultValue={event?.description??""}/></label>
        {!closed && <div className="grid gap-3 md:col-span-2">
          {alerts.map((a,i)=><div key={i} className="flex flex-wrap items-end gap-3 rounded-xl bg-slate-50 p-3">
            <label>Canal<select value={a.channel} onChange={e=>modify(i,{channel:e.target.value})}>
              <option value="IN_APP">Dans l’application</option><option disabled={!email} value="EMAIL">E-mail</option>
            </select></label>
            <label>Quand<select value={a.minutes} onChange={e=>modify(i,{minutes:e.target.value})}>
              <option value="0">Au début</option><option value="15">15 min avant</option><option value="60">1 h avant</option>
              <option value="1440">24 h avant</option><option value="custom">Date personnalisée</option>
            </select></label>
            {a.minutes==="custom" && <label>Date du rappel<input required type="datetime-local" value={a.time} onChange={e=>modify(i,{time:e.target.value})}/></label>}
            <button type="button" className="secondary" onClick={()=>setAlerts(rows=>rows.filter((_,j)=>i!==j))}>Retirer</button>
          </div>)}
          <div className="flex flex-wrap items-center gap-4"><button type="button" className="secondary" disabled={alerts.length>=20}
            onClick={()=>setAlerts(rows=>[...rows,{channel:"IN_APP",minutes:"15",time:""}])}>Ajouter un rappel</button>
            {!email && <Link className="text-sm underline" href="/settings/notifications">Activer le canal e-mail</Link>}
          </div>
          {event && <small>En cas de report, les rappels ouverts seront décalés du même intervalle.</small>}
          <button className="primary mt-2">{busy?"Enregistrement…":"Enregistrer l’événement"}</button>
        </div>}
      </fieldset>
      {error && <p role="alert" className="mt-4">{error}</p>}
    </form>
    {event && <>
      <div className="flex flex-wrap gap-3">
        {!closed && <>
          <button disabled={busy} className="secondary" onClick={()=>status("COMPLETED")}>Marquer comme terminé</button>
          <button disabled={busy} className="secondary" onClick={()=>status("CANCELLED")}>Annuler l’événement</button>
        </>}
        <button disabled={busy} className="secondary text-rose-700" onClick={()=>status("DELETE")}>Supprimer</button>
      </div>
      <section className="panel"><h2 className="text-xl font-bold">Rappels programmés</h2><ReminderList eventId={event.id}/></section>
    </>}
  </div>;
}
