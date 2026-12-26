"use client";
import {useRouter} from "next/navigation";
import {ImportFile} from "../../../../features/documents/Files";
import Link from "next/link";

export default function NewDocument(){
  const router=useRouter();
  return <section className="panel mx-auto max-w-2xl grid gap-6">
    <Link href="/documents">← Mes documents</Link><h1>Importer un document</h1>
    <ImportFile done={id=>router.replace("/documents/"+id+"?created=1")}/>
  </section>;
}
