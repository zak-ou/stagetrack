"use client";
import {useEffect,useState} from "react";
import {fileBlob,upload} from "../../services/session";
import {useData} from "../tracking/data";

export type Doc={id:string;name:string;description?:string;type:string;versionNumber:number;sizeBytes:number;applicationCount:number;updatedAt:string;archivedAt?:string};
export type Version={id:string;versionNumber:number;createdAt:string;originalFileName:string;notes?:string;mimeType:string;sizeBytes:number};
export type Attachment={id:string;applicationId:string;documentId:string;title:string;name:string;documentVersionId:string;versionNumber:number;originalFileName:string;detachedAt?:string;attachedAt:string};
export const labels:Record<string,string>={CV:"CV",COVER_LETTER:"Lettre de motivation",CERTIFICATE:"Certificat",DIPLOMA:"Diplôme",PORTFOLIO:"Portfolio",OTHER:"Autre"};
export const size=(n:number)=>n<1048576?Math.ceil(n/1024)+" Ko":(n/1048576).toFixed(1)+" Mo";
export const date=(s:string)=>new Date(s).toLocaleDateString("fr-FR");
export const types=Object.entries(labels).map(([v,t])=><option key={v} value={v}>{t}</option>);

export function Metadata({doc}:{doc?:Doc}){
  return <>
    <label>Nom du document<input required name="name" maxLength={160} defaultValue={doc?.name}/></label>
    <label>Type de document<select name="type" defaultValue={doc?.type}>{types}</select></label>
    <label>Description<textarea name="description" rows={2} maxLength={2000} defaultValue={doc?.description??""}/></label>
  </>;
}

export function ImportFile({id,done}:{id?:string;done:(id:string)=>void}){
  const [file,set]=useState<File>();
  const [progress,track]=useState<number>();
  const [error,fail]=useState("");
  const limits=useData<{maxBytes:number}>("documents/limits");
  const max=limits.data?.maxBytes;
  function choose(f?:File){
    fail(""); set(undefined);
    if(!f || !max)return;
    if(!f.size || f.size>max)return fail("Choisissez un fichier non vide de "+size(max)+" maximum.");
    if(!/\.(pdf|docx|png|jpe?g)$/i.test(f.name))return fail("Format non accepté.");
    set(f);
  }
  return <form className="grid gap-4" onSubmit={async e=>{
    e.preventDefault();
    if(!file || progress!==undefined)return;
    const body=new FormData(e.currentTarget);
    body.set("file",file);
    fail(""); track(0);
    try{
      const result=await upload<{id:string}>(id?"documents/"+id+"/versions":"documents",body,track);
      done(result.id);
    }catch(e){fail((e as Error).message);track(undefined)}
  }}>
    {!id && <Metadata/>}
    <label className="rounded-xl border-2 border-dashed border-teal-300 bg-teal-50 p-5 text-center text-teal-900"
      onDragOver={e=>e.preventDefault()} onDrop={e=>{e.preventDefault();if(progress===undefined)choose(e.dataTransfer.files[0])}}>
      {file?file.name+" · "+size(file.size):"Déposez un fichier ici ou sélectionnez-le"}
      <small>PDF, DOCX, PNG ou JPEG · {max?size(max)+" maximum":"Chargement…"}</small>
      <input type="file" disabled={!max||progress!==undefined} accept=".pdf,.png,.jpeg,.jpg,.docx" onChange={e=>choose(e.target.files?.[0])}/>
    </label>
    <label>Notes de version<textarea name="notes" maxLength={2000} rows={2}/></label>
    {progress!==undefined && <label>Envoi · {progress} %<progress className="w-full accent-teal-700" max={100} value={progress}/></label>}
    {(error||limits.error)&&<p role="alert">{error||limits.error}</p>}
    <button className="primary" disabled={!file||progress!==undefined}>{id?"Importer la version":"Importer le document"}</button>
  </form>;
}

export function Download({id,name}:{id:string;name:string}){
  const [error,fail]=useState("");
  return <><button className="secondary" onClick={async()=>{
    fail("");
    try{
      const link=document.createElement("a");
      link.href=URL.createObjectURL(await fileBlob(id));link.download=name;link.click();
      setTimeout(()=>URL.revokeObjectURL(link.href),30000);
    }catch{fail("Téléchargement impossible.")}
  }}>Télécharger</button>{error&&<p role="alert">{error}</p>}</>;
}

export function Preview({id}:{id:string}){
  const [url,set]=useState("");
  useEffect(()=>{
    let live=true, object="";
    fileBlob(id,true).then(blob=>{if(live)set(object=URL.createObjectURL(blob))}).catch(()=>{if(live)set("error")});
    return ()=>{live=false;if(object)URL.revokeObjectURL(object)};
  },[id]);
  if(url==="error")return <p role="alert">Aperçu indisponible.</p>;
  return url?<iframe title="Aperçu PDF" src={url} className="w-full h-[65vh] rounded-xl"/>:<div className="skeleton h-64"/>;
}
