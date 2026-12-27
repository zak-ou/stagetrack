"use client";
import {useParams,useSearchParams} from "next/navigation";
import Link from "next/link";
import {useState} from "react";
import {useData} from "../../../../features/tracking/data";
import {Doc,Version,Attachment,Metadata,Download,Preview,ImportFile,size,date,labels} from "../../../../features/documents/Files";
import {api} from "../../../../services/session";

export default function Detail(){
  const {id}=useParams<{id:string}>();
  const created=useSearchParams().get("created");
  const [revision,reload]=useState(0);
  const [selected,select]=useState("");
  const [message,notify]=useState(created?"Document importé.":"");
  const [problem,fail]=useState("");
  const path="documents/"+encodeURIComponent(id);
  const doc=useData<Doc>(path,revision);
  const versions=useData<Version[]>(path+"/versions",revision);
  const links=useData<Attachment[]>(path+"/applications?history=true",revision);
  const error=doc.error||versions.error||links.error;
  if(error)return <p role="alert">{error}</p>;
  const item=doc.data;
  if(!item||!versions.data||!links.data)return <div className="skeleton h-64"/>;
  const active=versions.data.find(v=>v.id===selected)??versions.data[0];
  function saved(text:string){notify(text);fail("");reload(r=>r+1)}
  return <div className="grid gap-5">
    <Link href="/documents">← Mes documents</Link>
    <div><p className="text-teal-800 font-bold">{labels[item.type]} · {item.archivedAt?"Archivé":"Version "+item.versionNumber}</p>
      <h1 className="mt-2 break-all">{item.name}</h1><p className="mt-2 whitespace-pre-wrap break-words">{item.description}</p></div>
    {message&&<p role="status">{message}</p>}{problem&&<p role="alert">{problem}</p>}
    <div className="grid gap-5 lg:grid-cols-[minmax(0,3fr)_minmax(0,2fr)] items-start">
      <section className="panel grid gap-4">
        <h2 className="text-xl font-bold">Version {active.versionNumber} · {active.originalFileName}</h2>
        {active.mimeType==="application/pdf"?<Preview key={active.id} id={active.id}/>:<p>La prévisualisation est disponible pour les PDF.</p>}
        <Download id={active.id} name={active.originalFileName}/>
        {item.type==="CV"&&!item.archivedAt&&<Link className="primary" href={"/ai/cv-matching?mode=cv-analysis&doc="+item.id+"&version="+active.id}>Analyser cette version du CV</Link>}
      </section>
      <aside className="grid gap-4 min-w-0">
        {!item.archivedAt&&<>
          <details className="panel"><summary className="font-bold cursor-pointer">Importer une nouvelle version</summary>
            <div className="mt-4"><ImportFile id={id} done={version=>{select(version);saved("Version importée.")}}/></div></details>
          <details className="panel"><summary className="font-bold cursor-pointer">Modifier les informations</summary>
            <form className="grid gap-4 mt-4" onSubmit={async e=>{
              e.preventDefault();
              try{await api(path,"PATCH",Object.fromEntries(new FormData(e.currentTarget)) as Record<string,string>);saved("Informations enregistrées.")}
              catch(e){fail((e as Error).message)}
            }}><Metadata doc={item}/><button className="primary">Enregistrer</button></form></details>
        </>}
        <section className="panel grid gap-3"><h2 className="font-bold">Historique des versions</h2>
          {versions.data.map(v=><button key={v.id} aria-pressed={v===active} onClick={()=>select(v.id)}
            className="text-left rounded-xl p-3 border border-slate-200 aria-pressed:bg-teal-50 aria-pressed:border-teal-600">
            <strong>Version {v.versionNumber}</strong> · {size(v.sizeBytes)} · {date(v.createdAt)}
            <p className="text-sm">{v.originalFileName}</p><small>{v.notes}</small>
          </button>)}
        </section>
        <section className="panel grid gap-3"><h2 className="font-bold">Candidatures associées</h2>
          {!links.data.length&&<p>Aucune association. Ajoutez ce document depuis une candidature.</p>}
          {links.data.map(l=><Link className="text-teal-800 underline" href={"/applications/"+l.applicationId} key={l.id}>
            {l.title} · v{l.versionNumber} · {date(l.attachedAt)} {l.detachedAt&&"· retirée le "+date(l.detachedAt)}
          </Link>)}
        </section>
      </aside>
    </div>
  </div>;
}
