import { getJson } from "../services/http";

export const dynamic = "force-dynamic";

export default async function Home() {
  const health = await getJson<{ status: string }>("/actuator/health").catch(() => null);
  const online = health?.status === "UP";

  return (
    <main className="min-h-screen bg-slate-950 text-white px-8 grid place-content-center">
      <div className="flex items-center gap-3 text-xl font-bold">
        <span aria-hidden className="rounded-xl bg-teal-300 text-slate-950 px-3 py-1">↗</span>
        StageTrack
      </div>
      <h1 className="my-8 max-w-3xl text-5xl sm:text-7xl font-semibold tracking-tight">
        Vos candidatures,<br/><span className="text-teal-300">au même endroit.</span>
      </h1>
      <p className="text-slate-300">Votre espace de suivi de stages et d’emplois est en préparation.</p>
      <div className="mt-8 flex items-center gap-6"><a href="/register" className="primary">Créer un compte</a><a href="/login">Se connecter</a></div>
      <div className="mt-12 flex gap-3 items-center border-t border-slate-800 pt-5 text-sm">
        <span className={`size-2 rounded-full ${online ? "bg-teal-300" : "bg-amber-400"}`}/>
        {online ? "API connectée" : "API indisponible"}
        <a className="ml-auto underline underline-offset-4" href="/">Actualiser</a>
      </div>
    </main>
  );
}
