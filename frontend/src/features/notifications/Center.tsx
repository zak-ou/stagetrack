"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { api } from "../../services/session";
import { useData } from "../tracking/data";
import { display, Page } from "../calendar/model";
import { Pager } from "../calendar/ReminderControls";

type Notice = {
  id:string; type:string; title:string; message:string; createdAt:string;
  readAt?:string; relatedResourceId?:string; relatedResourceType?:string;
};
const kinds:Record<string,string> = {
  INTERVIEW_REMINDER:"Entretien", FOLLOW_UP_REMINDER:"Relance", DEADLINE_REMINDER:"Échéance", SYSTEM:"Personnel",
};

function changed() { window.dispatchEvent(new Event("notices-changed")); }

function usePolling() {
  const [revision,set] = useState(0);
  useEffect(()=>{
    function refresh() { if (!document.hidden) set(n=>n+1); }
    const interval = setInterval(refresh,45000);
    document.addEventListener("visibilitychange",refresh);
    window.addEventListener("notices-changed",refresh);
    return ()=>{
      clearInterval(interval);
      document.removeEventListener("visibilitychange",refresh);
      window.removeEventListener("notices-changed",refresh);
    };
  },[]);
  return revision;
}

export function Bell() {
  const {data,error} = useData<{count:number}>("notifications/unread-count",usePolling());
  const count = data?.count;
  return <Link href="/notifications" aria-label={"Notifications"+(count===undefined?"":" · "+count+" non lues")}
    className="relative rounded-xl border border-slate-700 p-2 hover:bg-slate-800">
    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden>
      <path strokeLinejoin="round" strokeLinecap="round" d="M5 10a7 7 0 0 1 14 0c0 4 2 5 2 7H3c0-2 2-3 2-7ZM10 21h4"/>
    </svg>
    {(error || !!count) && <span className="absolute -right-2 -top-2 rounded-full bg-teal-300 px-1.5 text-xs font-semibold text-slate-950">
      {error ? "!" : count!>99?"99+":count}
    </span>}
  </Link>;
}

export function Center() {
  const [state,filter] = useState("");
  const [type,kind] = useState("");
  const [page,set] = useState(0);
  const [message,fail] = useState("");
  const {data,error} = useData<Page<Notice>>("notifications?status="+state+"&type="+type+"&size=10&page="+page,usePolling());
  async function update(path:string,method="PATCH") {
    if (method==="DELETE" && !confirm("Supprimer cette notification ?")) return;
    fail("");
    try {
      await api("notifications/"+path,method);
      if (page && data?.items.length===1 && (state==="UNREAD" || method==="DELETE")) set(page-1);
      changed();
    } catch(e) { fail((e as Error).message); }
  }
  return <div className="mx-auto grid max-w-4xl gap-6">
    <div className="flex flex-wrap items-center justify-between gap-4">
      <h1>Notifications</h1>
      <Link className="secondary" href="/settings/notifications">Préférences</Link>
    </div>
    <div className="flex flex-wrap gap-3">
      <select className="w-auto" aria-label="Lecture" value={state} onChange={e=>{set(0);filter(e.target.value);}}>
        <option value="">Toutes</option><option value="UNREAD">Non lues</option><option value="READ">Lues</option>
      </select>
      <select className="w-auto" aria-label="Type" value={type} onChange={e=>{set(0);kind(e.target.value);}}>
        <option value="">Tous les types</option>{Object.entries(kinds).map(([k,v])=><option key={k} value={k}>{v}</option>)}
      </select>
      <button className="primary sm:ml-auto" onClick={()=>{set(0);update("read-all");}}>Tout marquer comme lu</button>
    </div>
    {(message || error) && <p role="alert">{message || error}</p>}
    {!error && !data && <div className="skeleton h-44"/>}
    {data && <div className="panel">
      {!data.items.length && <p>Aucune notification à afficher.</p>}
      <ul className="divide-y divide-slate-200">
        {data.items.map(n=><li key={n.id} className="py-5 first:pt-0 last:pb-0">
          <div className="flex flex-wrap items-center gap-3 text-xs font-semibold text-slate-500">
            {!n.readAt && <span className="rounded-full bg-teal-100 px-3 py-1 text-teal-900">Non lue</span>}
            {kinds[n.type]} · {display(n.createdAt)}
          </div>
          <h2 className="mt-3 text-lg font-bold">{n.title}</h2>
          <p className="my-2 text-sm text-slate-600">{n.message}</p>
          <div className="flex flex-wrap gap-4 text-sm font-semibold text-teal-800">
            {n.relatedResourceType==="EVENT" && n.relatedResourceId &&
              <Link href={"/calendar?event="+n.relatedResourceId}>Voir l’événement →</Link>}
            {!n.readAt && <button onClick={()=>update(n.id+"/read")}>Marquer comme lue</button>}
            <button className="text-rose-700" onClick={()=>update(n.id,"DELETE")}>Supprimer</button>
          </div>
        </li>)}
      </ul>
      <Pager {...data} set={set}/>
    </div>}
  </div>;
}

export function Preferences() {
  const {data,error} = useData<{emailEnabled:boolean}>("notifications/preferences");
  const [enabled,setEnabled] = useState<boolean>();
  const [failure,fail] = useState("");
  const [busy,setBusy] = useState(false);
  const [notice,setNotice] = useState("");
  async function toggle(emailEnabled:boolean) {
    if (!emailEnabled && !confirm("Désactiver les e-mails et annuler tous les rappels e-mail en attente ?")) return;
    const previous = enabled ?? data?.emailEnabled;
    setEnabled(emailEnabled);
    setNotice(""); fail(""); setBusy(true);
    try {
      await api("notifications/preferences","PATCH",{emailEnabled});
      setNotice("Préférences enregistrées.");

    } catch(e) { setEnabled(previous); fail((e as Error).message); }
    finally { setBusy(false); }
  }
  return <div className="grid gap-5">
    <Link href="/notifications" className="font-semibold text-teal-800">← Notifications</Link>
    <h1>Préférences de notification</h1>
    <p>Les rappels dans l’application sont disponibles par défaut. Vous choisissez le canal de chaque rappel dans le calendrier.</p>
    <label className="flex items-center gap-3">
      <input type="checkbox" className="size-5 accent-teal-700" checked={enabled ?? Boolean(data?.emailEnabled)} disabled={busy || !data}
        onChange={e=>toggle(e.target.checked)}/>Autoriser les rappels par e-mail
    </label>
    <p className="text-sm text-slate-600">Seule l’adresse de votre compte reçoit ces messages. Aucun recruteur ne sera contacté.</p>
    {(failure || error) && <p role="alert">{failure || error}</p>}{notice && <p role="status">{notice}</p>}
  </div>;
}
