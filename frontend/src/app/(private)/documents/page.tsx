"use client";
import Link from "next/link";
import {useState} from "react";
import {useData} from "../../../features/tracking/data";
import {Doc,labels,date,size,types} from "../../../features/documents/Files";
import {api} from "../../../services/session";

export default function Library(){
  const [query,filter]=useState({q:"",type:"",archived:"false",sort:"updatedAt"});
  const [page,go]=useState(0);
  const [grid,toggle]=useState(true);
  const [revision,reload]=useState(0);
  const [message,notify]=useState(""), [problem,fail]=useState("");
  const params=new URLSearchParams({...query,page:String(page),size:"12",direction:query.sort==="name"?"asc":"desc"});
  const {data,error}=useData<{items:Doc[];total:number}>("documents?"+params,revision);
  function change(key:string,value:string){filter({...query,[key]:value});go(0)}
  async function archive(doc:Doc){
    if(!doc.archivedAt&&!confirm("Archiver ce document ? Ses versions resteront accessibles."))return;
    fail("");notify("");
    try{
      await api("documents/"+doc.id+(doc.archivedAt?"/restore":""),doc.archivedAt?"POST":"DELETE");
      notify(doc.archivedAt?"Document restauré.":"Document archivé.");
      if(data?.items.length===1 && page)go(page-1);
      reload(r=>r+1);
    }catch(e){fail((e as Error).message)}
  }
  return <div className="grid gap-6">
    <div className="flex items-center justify-between flex-wrap gap-4">
      <div><h1>Mes documents</h1><p className="text-slate-600 mt-2">Retrouvez chaque version de vos dossiers de candidature.</p></div>
      <Link href="/documents/new" className="primary">+ Importer un document</Link>
    </div>
    <div className="toolbar flex flex-wrap gap-2">
      <input className="flex-auto" placeholder="Rechercher un document" aria-label="Recherche" type="search" value={query.q} onChange={e=>change("q",e.target.value)}/>
      <select aria-label="Type" onChange={e=>change("type",e.target.value)}><option value="">Tous les types</option>{types}</select>
      <select aria-label="État" onChange={e=>change("archived",e.target.value)}><option value="false">Actifs</option><option value="true">Archivés</option></select>
      <select aria-label="Tri" onChange={e=>change("sort",e.target.value)}><option value="updatedAt">Modifiés récemment</option><option value="name">Nom A–Z</option><option value="sizeBytes">Taille décroissante</option></select>
      <button className="secondary" onClick={()=>toggle(!grid)}>{grid?"Vue liste":"Vue grille"}</button>
    </div>
    {message&&<p role="status">{message}</p>}
    {(error||problem)&&<p role="alert">{error||problem}</p>}
    {!data&&!error&&<div className="skeleton h-44"/>}
    {data&&!data.items.length&&<div className="panel text-center py-12">Aucun document ici. Modifiez les filtres ou <Link className="underline" href="/documents/new">importez un fichier</Link>.</div>}
    <div className={grid?"grid gap-4 sm:grid-cols-2 lg:grid-cols-3":"grid gap-2"}>
      {data?.items.map(doc=><article key={doc.id} className={"panel flex gap-4 "+(grid?"flex-col":"flex-wrap items-center")}>
        <div className="flex-1 min-w-40">
          <span className="text-xs font-bold text-teal-800 bg-teal-50 rounded-lg py-1 px-2">{labels[doc.type]}</span>
          <h2 className="mt-3 text-lg font-bold hover:underline"><Link href={"/documents/"+doc.id}>{doc.name}</Link></h2>
          {doc.type==="CV"&&!doc.archivedAt&&<Link className="text-teal-800 underline" href={"/ai/cv-matching?mode=cv-analysis&doc="+doc.id}>Analyser mon CV</Link>}
        </div>
        <div className="text-sm text-slate-600">Version {doc.versionNumber} · {size(doc.sizeBytes)} · {date(doc.updatedAt)}
          <p className="mt-1">{doc.applicationCount} candidature{doc.applicationCount===1?"":"s"}</p></div>
        <details><summary className="cursor-pointer text-teal-800 font-semibold">Actions</summary>
          <div className="flex gap-3 mt-2"><Link className="secondary" href={"/documents/"+doc.id}>Ouvrir</Link>
          <button className="secondary" onClick={()=>archive(doc)}>{doc.archivedAt?"Restaurer":"Archiver"}</button></div></details>
      </article>)}
    </div>
    {data&&data.total>12&&<div className="flex gap-3 justify-center items-center"><button disabled={!page} onClick={()=>go(page-1)}>Précédent</button>
      {page+1} / {Math.ceil(data.total/12)}<button disabled={(page+1)*12>=data.total} onClick={()=>go(page+1)}>Suivant</button></div>}
  </div>;
}
