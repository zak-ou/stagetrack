import { useDroppable } from "@dnd-kit/core";
import { ApplicationCard, Move } from "./ApplicationCard";
import { Card, colors, stages } from "../services/cards";

export function KanbanColumn({stage,cards,active,move,busy}: {
  stage:string; cards:Card[]; active?:Card; move:Move; busy:boolean;
}) {
  const {setNodeRef,isOver} = useDroppable({id:stage});
  const invalid = active && active.status !== stage && !active.allowedStatuses.includes(stage);
  return <section ref={setNodeRef} data-stage={stage} aria-label={stages[stage]}
    className={"min-h-96 w-[min(83vw,288px)] flex-none rounded-2xl border-2 p-3 "+
      (isOver ? invalid ? "border-rose-300 bg-rose-50" : "border-teal-500 bg-teal-50" : "border-transparent bg-slate-200/60")}>
    <div className="mb-4 flex items-center gap-2">
      <span className="size-2.5 rounded-full" style={{background: colors[stage]}}/>
      <h2 className="text-sm font-bold">{stages[stage]}</h2>
      <span className="ml-auto rounded-full bg-white px-2 py-1 text-xs font-bold">{cards.length}</span>
    </div>
    {isOver && invalid && <p className="mb-3 text-sm text-rose-800">Transition indisponible</p>}
    <div className="grid gap-3">
      {cards.map(card=><ApplicationCard key={card.id} card={card} move={move} busy={busy}/>)}
      {!cards.length && <p className="rounded-xl border border-dashed border-slate-300 px-2 py-8 text-center text-sm text-slate-500">
        {active && !invalid ? "Déposer ici" : "Aucune candidature"}
      </p>}
    </div>
  </section>;
}
