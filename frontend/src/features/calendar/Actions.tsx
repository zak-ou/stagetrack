"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { useData } from "../tracking/data";
import { addDays, day, Deadline, delivery, display, EventData, Page } from "./model";
import { Pager, ReminderList } from "./ReminderControls";

type Group = "interviews" | "upcoming" | "overdue" | "deadlines";
const names:Record<Group,string> = {
  interviews:"Prochains entretiens",upcoming:"Relances à effectuer",overdue:"Relances en retard",deadlines:"Offres à échéance sous 7 jours",
};
function ActionList({group,compact=false}: {group:Group; compact?:boolean}) {
  const [page,set] = useState(0);
  const [revision,refresh] = useState(0);
  useEffect(()=>{
    const interval = setInterval(()=>{if(!document.hidden) refresh(n=>n+1);},60000);
    return ()=>clearInterval(interval);
  },[]);
  const today = new Date();
  const path = group==="deadlines" ? "events/deadlines?from="+day(today)+"&to="+day(addDays(today,7))
    : "events?type="+(group==="interviews"?"INTERVIEW":"FOLLOW_UP")+"&timing="+(group==="overdue"?"overdue":"upcoming");
  const {data,error} = useData<Page<EventData|Deadline>>(path+"&size="+(compact?3:10)+"&page="+page,revision);
  return <section className="panel">
    <h3 className="mb-3 flex items-center justify-between gap-3 font-bold">{names[group]}
      {data && <span className={"rounded-full px-2 py-1 text-sm "+(group==="overdue" && data.total?"bg-rose-100 text-rose-800":"bg-slate-100")}>{data.total}</span>}
    </h3>
    {error ? <p role="alert">{error}</p> : !data ? <div className="skeleton h-14"/> :
      <>
        {!data.items.length && <p className="text-sm text-slate-500">Aucun élément à afficher.</p>}
        <ul className="divide-y divide-slate-100">
          {data.items.map(item=><li key={item.id} className="py-3 text-sm">
            {"deadline" in item ?
              <Link href={"/offers/"+item.id}>
                <b className="block text-teal-800">{item.title} · {item.companyName}</b>
                {display(item.deadline+"T12:00",true)}
              </Link> :
              <>
                <Link href={"/calendar?event="+item.id} className="block font-semibold text-teal-800">{item.title}</Link>
                <time dateTime={item.startAt}>{display(item.startAt,item.allDay)}</time>
                {item.applicationId && <Link className="ml-2 underline" href={"/applications/"+item.applicationId}>Candidature</Link>}
              </>}
          </li>)}
        </ul>
        <Pager {...data} set={set}/>
      </>}
  </section>;
}

export function Upcoming() {
  return <section className="grid gap-4">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <h2 className="text-2xl font-bold tracking-tight">Prochaines actions</h2>
      <Link className="font-semibold text-teal-800" href="/calendar">Voir le calendrier →</Link>
    </div>
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <ActionList group="interviews" compact/><ActionList group="upcoming" compact/>
      <ActionList group="overdue" compact/><ActionList group="deadlines" compact/>
    </div>
  </section>;
}

export function RemindersPage() {
  const [status,set] = useState("");
  return <div className="grid gap-6">
    <div className="flex flex-wrap items-center justify-between gap-4">
      <h1>Relances et rappels</h1>
      <Link className="primary" href="/calendar?new=1&type=FOLLOW_UP">Programmer une relance</Link>
    </div>
    <p>Les relances vous aident à organiser vos démarches. Aucun message automatique ne part vers un recruteur.</p>
    <div className="grid gap-5 lg:grid-cols-2"><ActionList group="overdue"/><ActionList group="upcoming"/></div>
    <section className="panel">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-xl font-bold">Mes rappels</h2>
        <select className="w-auto" aria-label="Statut du rappel" value={status} onChange={e=>set(e.target.value)}>
          <option value="">Tous les statuts</option>
          {Object.entries(delivery).map(([k,v])=><option key={k} value={k}>{v}</option>)}
        </select>
      </div>
      <ReminderList key={status} status={status}/>
    </section>
  </div>;
}
