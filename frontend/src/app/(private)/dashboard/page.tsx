"use client";

import Link from "next/link";
import { useState } from "react";
import { useSession } from "../../../features/Session";
import { Upcoming } from "../../../features/calendar/Actions";
import { useDashboard } from "../../../features/dashboard/hooks/useDashboard";
import { indicators } from "../../../features/dashboard/services/statistics";
import { StatCard } from "../../../features/dashboard/components/StatCard";
import { StatusChart } from "../../../features/dashboard/components/StatusChart";
import { ApplicationTrendChart } from "../../../features/dashboard/components/ApplicationTrendChart";
import { ConversionFunnel, Ranking } from "../../../features/dashboard/components/ConversionFunnel";
import { RecentActivity } from "../../../features/dashboard/components/RecentActivity";
import { choices } from "../../../features/tracking/model";

const palette = ["#0d9488","#2563eb","#d97706","#8251ce","#0891b2","#059669","#e05263","#0d9488","#0d9488"];

function Panel({title,children}: {title:string;children:React.ReactNode}) {
  return <section className="panel"><h2 className="mb-5 text-lg font-bold">{title}</h2>{children}</section>;
}

export default function Dashboard() {
  const { user } = useSession();
  const [period,setPeriod] = useState("all");
  const [from,setFrom] = useState("");
  const [to,setTo] = useState("");
  const invalid = period==="custom" && (!from || !to || from>to);
  const query = invalid ? "" : new URLSearchParams({period,...(period==="custom"?{from,to}:{})}).toString();
  const {data,error,retry} = useDashboard(query);

  return <div className="grid gap-6">
    <section className="rounded-3xl bg-slate-950 p-6 text-white sm:p-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="wrap-anywhere">Bonjour, {user.firstName} !</h1>
        <Link className="text-sm text-teal-200 underline-offset-4 hover:underline" href="/settings/profile">Voir mon profil</Link>
      </div>
      <div className="mt-6 flex flex-wrap items-center gap-3 text-sm">
        <Link className="primary" href="/applications/new">+ Nouvelle candidature</Link>
        <Link className="shortcut" href="/companies/new">Ajouter une entreprise</Link>
        <Link className="shortcut" href="/offers/new">Enregistrer une offre</Link>
        <Link className="shortcut" href="/board">Ouvrir le Kanban →</Link>
      </div>
    </section>
    <Upcoming/>
    <div className="flex flex-wrap items-end justify-between gap-4">
      <div>
        <h2 className="text-2xl font-bold tracking-tight">Vue d’ensemble</h2>
        <p className="mt-1 text-sm text-slate-600">Candidatures créées sur la période, hors archives.</p>
      </div>
      <div className="flex flex-wrap items-end gap-3">
        <label>Période<select value={period} onChange={e=>setPeriod(e.target.value)}>
          <option value="all">Toute la période</option>
          {[7,30,90].map(n=><option key={n} value={n}>{n} derniers jours</option>)}
          <option value="custom">Personnalisée</option>
        </select></label>
        {period==="custom" && <>
          <label>Du<input type="date" value={from} onChange={e=>setFrom(e.target.value)}/></label>
          <label>Au<input type="date" value={to} onChange={e=>setTo(e.target.value)}/></label>
        </>}
      </div>
    </div>
    {invalid ? <p role="status">Sélectionnez une date de début et une date de fin dans cet ordre.</p> :
      error ? <p role="alert">Impossible de charger les statistiques. <button className="underline" onClick={retry}>Réessayer</button></p> :
      !data ? <div className="grid grid-cols-2 gap-4 md:grid-cols-3" aria-label="Chargement des statistiques">
        {Array.from({length:9},(_,i)=><div key={i} className="skeleton h-28"/>)}
      </div> : <>
        <dl className="grid grid-cols-2 gap-3 md:grid-cols-3">
          {(Object.keys(indicators) as (keyof typeof indicators)[]).map((key,i)=>
            <StatCard key={key} label={indicators[key]} value={data.summary[key]} color={palette[i]} percent={key.endsWith("Rate")}/>)}
        </dl>
        <details className="text-sm text-slate-600">
          <summary className="cursor-pointer font-semibold text-teal-800">Comment lire les indicateurs ?</summary>
          <p className="mt-2">Les candidatures actives incluent les brouillons et excluent les décisions finales et les retraits.
            Les envois et les examens composent les dossiers en attente. Chaque compteur de statut reflète la situation actuelle.</p>
          <p>Réponse = dossiers examinés ou ayant progressé, y compris les refus, divisés par les dossiers hors brouillons et retraits.
            Acceptation = acceptations divisées par les décisions acceptées ou refusées. Sans dénominateur, le taux est de 0 %.</p>
        </details>
        {data.summary.total ? <div className="grid gap-5 lg:grid-cols-2">
          <Panel title="Répartition par statut"><StatusChart rows={data.statuses}/></Panel>
          <Panel title="Créations par semaine"><ApplicationTrendChart rows={data.trends}/></Panel>
          <Panel title="Types de contrat"><Ranking rows={data.contracts.map(r=>({...r,
            label:choices.employmentType[r.label] ?? "Spontanée"}))}/></Panel>
          <Panel title="Entreprises les plus contactées"><Ranking rows={data.companies}/></Panel>
          <Panel title="Entonnoir de conversion"><ConversionFunnel rows={data.funnel}/></Panel>
          <RecentActivity rows={data.activity}/>
        </div> : <>
          <div className="panel text-center">
            <p className="mb-4">Aucune candidature sur cette période.</p>
            <Link className="primary" href="/applications/new">Créer une candidature</Link>
          </div>
          <RecentActivity rows={data.activity}/>
        </>}
      </>}
  </div>;
}
