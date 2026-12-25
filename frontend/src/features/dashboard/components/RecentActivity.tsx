import Link from "next/link";
import { Activity } from "../services/statistics";
import { stages } from "../../board/services/cards";

const routes = {COMPANY:"companies",OFFER:"offers",STATUS:"applications",APPLICATION:"applications"};
const labels = {COMPANY:"Entreprise ajoutée",OFFER:"Offre enregistrée",APPLICATION:"Candidature créée"};

export function RecentActivity({rows}: {rows:Activity[]}) {
  return <section className="panel">
    <h2 className="mb-4 text-lg font-bold">Activité récente</h2>
    {!rows.length && <p>Aucune activité sur cette période.</p>}
    <ol className="divide-y divide-slate-100">
      {rows.map((row,i)=><li key={row.id+row.occurredAt+i}>
        <Link className="flex flex-wrap items-center gap-x-4 gap-y-2 py-3 hover:text-teal-800"
          href={"/"+routes[row.kind]+"/"+row.id}>
          <span aria-hidden className="grid size-8 place-items-center rounded-full bg-teal-50 text-teal-800">
            {row.kind==="STATUS" ? "→" : "+"}
          </span>
          <div className="min-w-0 flex-1">
            <p className="font-semibold">{row.title}</p>
            <p className="text-sm text-slate-600">{row.kind==="STATUS" ?
              (row.correction ? "Correction · " : "")+stages[row.previousStatus!] + " → " + stages[row.newStatus!] : labels[row.kind]}</p>
          </div>
          <time dateTime={row.occurredAt} className="text-xs text-slate-500">
            {new Date(row.occurredAt).toLocaleString("fr-FR",{dateStyle:"medium",timeStyle:"short"})}
          </time>
        </Link>
      </li>)}
    </ol>
  </section>;
}
