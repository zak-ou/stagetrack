"use client";

import Link from "next/link";
import { useSession } from "../../../features/Session";

export default function Dashboard() {
  const { user } = useSession();
  return <>
    <p className="mb-6 text-xs font-bold uppercase tracking-widest text-teal-800">Tableau de bord</p>
    <h1 className="break-words">Bonjour, {user.firstName} !</h1>
    <p className="my-6 text-slate-600">Votre espace est prêt. Vous pouvez mettre à jour vos coordonnées et gérer la sécurité de votre compte.</p>
    <Link className="primary" href="/settings/profile">Voir mon profil</Link>
  </>;
}
