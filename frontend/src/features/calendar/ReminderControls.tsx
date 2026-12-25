"use client";

import Link from "next/link";
import { useState } from "react";
import { api } from "../../services/session";
import { useData } from "../tracking/data";
import { delivery, display, localDateTime, Page, Reminder } from "./model";

export function ReminderRow({item, refresh, showLink=false}: {
  item:Reminder; refresh:()=>void; showLink?:boolean;
}) {
  const [edit,setEdit] = useState(false);
  const [error,setError] = useState("");
  const [busy,setBusy] = useState(false);
  async function change(value?:string) {
    if (!value && !confirm("Annuler ce rappel ?")) return;
    setBusy(true);
    try {
      await api("reminders/"+item.id, value?"PATCH":"DELETE",value ? {remindAt:new Date(value).toISOString()} : undefined);
      setEdit(false);
      refresh();
    } catch(e) { setError((e as Error).message); }
    finally { setBusy(false); }
  }
  return <li className="grid gap-2 py-4 text-sm">
    <div className="flex flex-wrap items-center justify-between gap-2">
      <b>{display(item.remindAt)} · {item.channel==="EMAIL"?"E-mail":"Dans l’application"}</b>
      <span>{delivery[item.status]}{item.retryCount>0 && " · "+item.retryCount+" échec(s)"}</span>
    </div>
    <div className="flex flex-wrap gap-4 font-semibold text-teal-800">
      {showLink && <Link href={"/calendar?event="+item.eventId}>Voir l’événement →</Link>}
      {!["SENT","CANCELLED"].includes(item.status) && <>
        <button disabled={busy} onClick={()=>setEdit(!edit)}>Modifier le rappel</button>
        <button disabled={busy} onClick={()=>change()}>Annuler le rappel</button>
      </>}
    </div>
    {edit && <form className="flex flex-wrap gap-2" onSubmit={e=>{
      e.preventDefault(); change(String(new FormData(e.currentTarget).get("remindAt")));
    }}>
      <label>Nouvelle date<input required type="datetime-local" name="remindAt" defaultValue={localDateTime(new Date(item.remindAt))}/></label>
      <button className="secondary" disabled={busy}>Enregistrer le rappel</button>
    </form>}
    {error && <p role="alert">{error}</p>}
  </li>;
}

export function Pager({page,total,size,set}: {page:number;total:number;size:number;set:(n:number)=>void}) {
  if (total<=size && !page) return null;
  return <div className="mt-4 flex items-center justify-between text-sm">
    <button disabled={!page} onClick={()=>set(page-1)}>← Précédent</button>
    <span>{page+1} / {Math.max(1,Math.ceil(total/size))}</span>
    <button disabled={(page+1)*size>=total} onClick={()=>set(page+1)}>Suivant →</button>
  </div>;
}

export function ReminderList({eventId,status=""}:{eventId?:string;status?:string}) {
  const [revision,reload] = useState(0);
  const [page,set] = useState(0);
  const {data,error} = useData<Page<Reminder>>((eventId?"events/"+eventId+"/":"")+"reminders?size=10&page="+page+"&status="+status,revision);
  if (error) return <p role="alert">{error}</p>;
  if (!data) return <div className="skeleton h-16"/>;
  return <>
    {!data.items.length && <p className="mt-3 text-sm text-slate-600">Aucun rappel.</p>}
    <ul className="divide-y divide-slate-200">
      {data.items.map(r=><ReminderRow key={r.id} item={r} showLink={!eventId} refresh={()=>reload(n=>n+1)}/>)}
    </ul>
    <Pager {...data} set={set}/>
  </>;
}
