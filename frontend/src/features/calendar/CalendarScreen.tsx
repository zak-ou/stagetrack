"use client";

import FullCalendar from "@fullcalendar/react";
import dayGrid from "@fullcalendar/daygrid";
import timeGrid from "@fullcalendar/timegrid";
import list from "@fullcalendar/list";
import interaction from "@fullcalendar/interaction";
import fr from "@fullcalendar/core/locales/fr";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { allPages, colors, day, Deadline, EventData, kinds, states, zone } from "./model";
import { EventEditor } from "./EventEditor";

type Params = {event?:string;new?:string;date?:string;type?:string;applicationId?:string;jobOfferId?:string;done?:string};
const feedback:Record<string,string> = {
  saved:"Événement enregistré.", unchanged:"Entretien enregistré. Le statut de la candidature reste inchangé.",
  COMPLETED:"Événement terminé.", CANCELLED:"Événement annulé.", DELETE:"Événement supprimé.",
};
const plugins = [dayGrid,timeGrid,list,interaction];

export function CalendarScreen({params}: {params:Params}) {
  const router = useRouter();
  const [range,setRange] = useState<{start:Date;end:Date}>();
  const [type,setType] = useState("");
  const [status,setStatus] = useState("");
  const [retry,reload] = useState(0);
  const [error,setError] = useState("");
  const [loading,busy] = useState(true);
  const [events,setEvents] = useState<EventData[]>([]);
  const [deadlines,setDeadlines] = useState<Deadline[]>([]);
  const editing = Boolean(params.event || params.new);
  useEffect(()=>{
    if (!range || editing) return;
    let live = true;
    const query = new URLSearchParams({from:range.start.toISOString(),to:range.end.toISOString(),type,status});
    busy(true); setError("");
    Promise.all([
      allPages<EventData>("events?"+query),
      (!type || type==="APPLICATION_DEADLINE") && (!status || status==="SCHEDULED") ?
        allPages<Deadline>("events/deadlines?from="+day(range.start)+"&to="+day(range.end)) : Promise.resolve([]),
    ]).then(([rows,offers])=>{
      if(live) { setEvents(rows); setDeadlines(offers); }
    }).catch(e=>{if(live) setError(e.message);}).finally(()=>{if(live) busy(false);});
    return ()=>{live=false;};
  },[range,type,status,editing,retry]);

  if (editing) return <EventEditor draft={{...params,id:params.event}}/>;
  const items = [
    ...events.map(row=>({
      id:row.id, title:(row.status==="SCHEDULED"?"":states[row.status]+" · ")+row.title,
      start:row.startAt,end:row.endAt,allDay:row.allDay,
      color:row.status==="SCHEDULED"?colors[row.type]:"#64748b",
      extendedProps:{path:"/calendar?event="+row.id},
    })),
    ...deadlines.map(offer=>({
      id:"deadline-"+offer.id,title:"Limite · "+offer.title+" · "+offer.companyName,start:offer.deadline,
      allDay:true,color:colors.APPLICATION_DEADLINE,extendedProps:{path:"/offers/"+offer.id},
    })),
  ];
  return <div className="agenda grid min-w-0 gap-5">
    <div className="flex flex-wrap items-center justify-between gap-4">
      <div><h1>Calendrier</h1><p className="mt-2 text-sm text-slate-600">Heure locale · {zone()}</p></div>
      <div className="flex flex-wrap gap-2"><Link className="secondary" href="/reminders">Mes relances</Link>
        <Link className="primary" href="/calendar?new=1">+ Nouvel événement</Link></div>
    </div>
    {params.done && feedback[params.done] && <p role="status">{feedback[params.done]}</p>}
    <div className="flex flex-wrap items-center gap-3">
      <div className="flex max-w-full gap-2">
        <select aria-label="Type" value={type} onChange={e=>setType(e.target.value)}><option value="">Tous les types</option>
          {Object.entries(kinds).map(([k,v])=><option key={k} value={k}>{v}</option>)}</select>
        <select aria-label="Statut" value={status} onChange={e=>setStatus(e.target.value)}><option value="">Tous les statuts</option>
          {Object.entries(states).map(([k,v])=><option key={k} value={k}>{v}</option>)}</select>
      </div>
      <div className="flex flex-wrap gap-4 text-xs font-semibold md:ml-auto">
        {Object.entries(kinds).map(([k,v])=><span key={k} className="flex items-center gap-2">
          <span className="size-2.5 rounded-full" style={{background:colors[k]}}/>{v}</span>)}
      </div>
    </div>
    {error && <p role="alert">{error} <button onClick={()=>reload(n=>n+1)}>Réessayer</button></p>}
    <div className="panel">
      <FullCalendar key={params.date} plugins={plugins} locale={fr} initialDate={params.date || undefined}
        initialView="dayGridMonth" timeZone="local" height="auto" nowIndicator
        headerToolbar={{left:"prev,next today",center:"title",right:"dayGridMonth,timeGridWeek,listMonth"}}
        buttonText={{today:"Aujourd’hui",month:"Mois",week:"Semaine",list:"Liste"}}
        dayMaxEvents={3} eventInteractive events={loading || error ? [] : items}
        datesSet={({start,end})=>setRange(old=>old?.start.getTime()===start.getTime() && old.end.getTime()===end.getTime()?old:{start,end})}
        dateClick={info=>router.push("/calendar?new=1&date="+day(info.date))}
        eventClick={info=>router.push(info.event.extendedProps.path)}/>
      {loading && <div className="skeleton mt-2 h-10" aria-label="Chargement des événements"/>}
      {!loading && !error && !items.length && <p className="py-4 text-center text-sm text-slate-600">Aucun événement sur cette période.</p>}
    </div>
  </div>;
}
