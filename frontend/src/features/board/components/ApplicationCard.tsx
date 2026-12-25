import Link from "next/link";
import { useState } from "react";
import { useDraggable } from "@dnd-kit/core";
import { choices, date } from "../../tracking/model";
import { Badge } from "../../tracking/List";
import { Card, stages } from "../services/cards";

export type Move = (id:string, status:string) => void;

function Identity({card}: {card:Card}) {
  const [failed, setFailed] = useState(false);
  return <div className="flex items-center gap-2">
    {card.logoUrl && !failed ?
      <img src={card.logoUrl} referrerPolicy="no-referrer" alt="" onError={()=>setFailed(true)}
        className="size-8 flex-none rounded-lg object-contain"/> :
      <span className="grid size-8 flex-none place-items-center rounded-lg bg-teal-50 font-bold text-teal-800">
        {card.companyName[0]?.toUpperCase()}
      </span>}
    <span className="truncate text-sm font-semibold text-slate-600">{card.companyName}</span>
  </div>;
}

export function ApplicationCard({card,move,busy}: {card:Card;move:Move;busy:boolean}) {
  const disabled = busy || !card.allowedStatuses.length;
  const {setNodeRef,setActivatorNodeRef,attributes,listeners,isDragging} = useDraggable({id:card.id,disabled});
  return <article ref={setNodeRef} data-card={card.id}
    className={"relative rounded-2xl border border-slate-200 bg-white p-4 shadow-sm hover:border-teal-400 "+(isDragging?"opacity-30":"")}>
    <div className="flex items-center justify-between gap-2">
      <div className="min-w-0"><Identity card={card}/></div>
      {!disabled && <button {...attributes} {...listeners} ref={setActivatorNodeRef}
        aria-label={"Déplacer "+card.title} className="relative z-10 cursor-grab touch-none px-2 text-xl text-slate-500">⠿</button>}
    </div>
    <h3 className="mt-3 font-bold wrap-anywhere">
      <Link href={"/applications/"+card.id} className="after:absolute after:inset-0 after:rounded-2xl">{card.title}</Link>
    </h3>
    <p className="my-2 text-sm text-slate-600">
      {card.employmentType ? choices.employmentType[card.employmentType] : "Spontanée"}
      {" · "}{card.appliedAt ? date(card.appliedAt) : "Sans date"}
    </p>
    <div className="flex items-center justify-between gap-1">
      <Badge value={card.status}/>
      <span className={"text-xs font-semibold "+(card.priority==="HIGH"?"text-rose-700":"text-slate-600")}>
        {choices.priority[card.priority]}
      </span>
    </div>
    <details className="relative z-10 mt-3 border-t border-slate-100 pt-2 text-sm">
      <summary className="cursor-pointer font-semibold text-teal-800">Actions</summary>
      <div className="mt-2 grid gap-1">
        <Link className="py-2 underline" href={"/applications/"+card.id}>Voir la fiche</Link>
        {card.allowedStatuses.map(next=><button key={next} disabled={busy}
          className="rounded-lg p-2 text-left hover:bg-slate-100" onClick={()=>move(card.id,next)}>
          Passer à « {stages[next]} »
        </button>)}
      </div>
    </details>
  </article>;
}
