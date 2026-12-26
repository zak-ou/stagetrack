"use client";
import Link from "next/link";
import {useState} from "react";
import {api} from "../../services/session";
import {useData,useOptions} from "../tracking/data";
import {Attachment,Version,ImportFile,Download,date} from "./Files";

export function Attachments({app,archived}:{app:string;archived:boolean}){
  const [revision,reload]=useState(0);
  const [doc,choose]=useState(""), [version,select]=useState("");
  const [problem,fail]=useState(""), [message,notify]=useState("");
  const [busy,wait]=useState(false);
  const url="applications/"+app+"/documents";
  const links=useData<Attachment[]>(url+"?history=true",revision);
  const docs=useOptions(archived?"":"documents?sort=name&direction=asc&revision="+revision);
  const versions=useData<Version[]>(doc?"documents/"+doc+"/versions":"");
  const error=problem||links.error||docs?.error||versions.error;
  async function change(remove?:string,newDoc?:string){
    fail("");notify("");wait(true);
    try{
      if(remove)await api(url+"/"+remove,"DELETE");
      else{
        const key=newDoc?(await api<Version[]>("documents/"+newDoc+"/versions")).find(v=>v.versionNumber===1)?.id:version;
        if(!key)throw new Error("Choisissez une version.");
        await api(url,"POST",{documentVersionId:key});
      }
      notify(remove?"Association retirée.":newDoc?"Document importé et associé.":"Version associée.");
      choose("");select("");
    }catch(e){fail((newDoc?"Document importé dans la bibliothèque. Association impossible. ":"")+(e as Error).message)}
    finally{wait(false);reload(r=>r+1)}
  }
  return <section className="panel grid gap-4">
    <h2 className="font-bold text-xl">Documents de la candidature</h2>
    {error&&<p role="alert">{error}</p>}{message&&<p role="status">{message}</p>}
    {!links.data&&!error&&<div className="skeleton h-12"/>}
    {links.data&&!links.data.some(l=>!l.detachedAt)&&<p>Aucun fichier associé.</p>}
    {links.data?.map(l=><div key={l.id} className="flex items-center flex-wrap gap-3 border-b border-slate-200 pb-3">
      <div className="flex-1 min-w-36"><Link className="text-teal-800 font-bold underline" href={"/documents/"+l.documentId}>{l.name} · v{l.versionNumber}</Link>
        <p className="text-sm">{l.originalFileName} · {date(l.attachedAt)} {l.detachedAt&&"· retiré le "+date(l.detachedAt)}</p></div>
      <Download id={l.documentVersionId} name={l.originalFileName}/>
      {!l.detachedAt&&!archived&&<button disabled={busy} onClick={()=>confirm("Retirer cette association ?")&&change(l.id)}>Retirer</button>}
    </div>)}
    {!archived&&<>
      <div className="grid gap-3 sm:grid-cols-3 items-end">
        <label>Document existant<select value={doc} onChange={e=>{choose(e.target.value);select("")}}>
          <option value="">Choisir un document</option>{docs?.rows.map(d=><option key={d.id} value={d.id}>{d.name}</option>)}
        </select></label>
        <label>Version exacte<select value={version} disabled={!versions.data} onChange={e=>select(e.target.value)}>
          <option value="">Choisir une version</option>{versions.data?.map(v=><option key={v.id} value={v.id}>v{v.versionNumber} · {v.originalFileName}</option>)}
        </select></label>
        <button className="primary" disabled={!version||busy} onClick={()=>change()}>Associer la version</button>
      </div>
      <details key={revision}><summary className="text-teal-800 font-bold cursor-pointer">Importer et associer un nouveau document</summary>
        <div className="max-w-xl mt-4"><ImportFile done={id=>change(undefined,id)}/></div></details>
    </>}
  </section>;
}
