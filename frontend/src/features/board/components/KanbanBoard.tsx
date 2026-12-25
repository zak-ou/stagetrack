"use client";

import Link from "next/link";
import { useRef, useState } from "react";
import { DndContext, DragOverlay, PointerSensor, pointerWithin, useSensor, useSensors } from "@dnd-kit/core";
import { useBoard } from "../hooks/useBoard";
import { stages } from "../services/cards";
import { blank, BoardFilters, matches } from "./BoardFilters";
import { KanbanColumn } from "./KanbanColumn";

export function KanbanBoard() {
  const {cards, move, saving, notice, error, reload, clear} = useBoard();
  const [filters, change] = useState(blank);
  const [drag, setDrag] = useState("");
  const strip = useRef<HTMLDivElement>(null);
  const sensors = useSensors(useSensor(PointerSensor,{activationConstraint:{distance:6}}));
  const visible = cards?.filter(card=>matches(card,filters)) ?? [];
  const active = visible.find(card=>card.id===drag);
  function scroll(direction:number) {
    const el = strip.current;
    el?.scrollBy({left:direction*((el.firstElementChild?.clientWidth ?? 284)+20),behavior:"smooth"});
  }

  return <div className="grid min-w-0 gap-6">
    <div className="flex flex-wrap items-center justify-between gap-4">
      <div><h1>Tableau Kanban</h1>
        <p className="mt-2 text-sm text-slate-600">Glissez les cartes par la poignée ou utilisez le menu Actions.</p>
      </div>
      <Link className="primary" href="/applications/new">+ Nouvelle candidature</Link>
    </div>
    {error && <p role="alert">{error} <button className="underline" onClick={reload}>Recharger</button></p>}
    {!cards && !error && <div className="skeleton h-96" aria-label="Chargement du tableau"/>}
    {cards && <>
      <BoardFilters cards={cards} filters={filters} change={change}/>
      {filters.to && filters.from > filters.to && <p role="alert">La date de fin précède la date de début.</p>}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="text-sm font-semibold" aria-live="polite">
          {saving ? "Enregistrement…" : notice || (visible.length+" sur "+cards.length+" candidatures")}
        </div>
        <div className="flex gap-2">
          <button className="secondary" aria-label="Colonnes précédentes" onClick={()=>scroll(-1)}>←</button>
          <button className="secondary" aria-label="Colonnes suivantes" onClick={()=>scroll(1)}>→</button>
        </div>
      </div>
      {!visible.length && <p>{cards.length ? "Aucun résultat. Modifiez vos filtres." : "Créez votre première candidature pour commencer le suivi."}</p>}
      <DndContext sensors={sensors} collisionDetection={pointerWithin}
        onDragStart={({active})=>{clear();setDrag(String(active.id));}}
        onDragCancel={()=>setDrag("")}
        onDragEnd={({active,over})=>{setDrag(""); if(over) move(String(active.id),String(over.id));}}>
        <div ref={strip} tabIndex={0} aria-label="Colonnes du Kanban"
          className="flex min-w-0 gap-4 overflow-x-auto overscroll-x-contain pb-5">
          {Object.keys(stages).map(stage=><KanbanColumn stage={stage} key={stage} active={active}
            cards={visible.filter(card=>card.status===stage)} move={move} busy={saving}/>)}
        </div>
        <DragOverlay dropAnimation={null}>
          {active && <div className="rounded-2xl border-2 border-teal-400 bg-white p-5 shadow-xl">
            <p className="text-sm text-slate-600">{active.companyName}</p><b>{active.title}</b>
          </div>}
        </DragOverlay>
      </DndContext>
    </>}
  </div>;
}
