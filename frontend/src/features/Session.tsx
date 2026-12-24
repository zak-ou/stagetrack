"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { createContext, useContext, useEffect, useState } from "react";
import { Brand } from "../components/Brand";
import { logout, personal, Profile } from "../services/session";

const Session = createContext<{user: Profile; save: (user: Profile) => void} | null>(null);
export function useSession() {
  const value = useContext(Session);
  if (!value) throw new Error("Session manquante");
  return value;
}

const links = [
  ["/dashboard", "Accueil"], ["/companies", "Entreprises"], ["/offers", "Offres"],
  ["/applications", "Candidatures"], ["/settings/profile", "Profil"], ["/settings/security", "Sécurité"],
];

export function PrivateArea({ children }: { children: React.ReactNode }) {
  const path = usePathname();
  const [user, save] = useState<Profile>();
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  useEffect(() => {
    let live = true;
    function check() {
      personal<Profile>().then(profile => {
        if (live) { save(profile); setError(""); }
      }).catch(e => { if (live) setError(e.message); });
    }
    check();
    const timer = setInterval(check, 9 * 60 * 1000);
    window.addEventListener("focus", check);
    return () => { live = false; clearInterval(timer); window.removeEventListener("focus", check); };
  }, [path]);

  async function exit() {
    setBusy(true);
    try { await logout(); window.location.replace("/login"); }
    catch { setError("Déconnexion impossible. Réessayez."); setBusy(false); }
  }

  if (!user) return <main className="grid min-h-dvh place-items-center">
    {error ? <p role="alert">{error} <a href={path}>Réessayer</a></p> : "Vérification de la session…"}
  </main>;

  return <Session.Provider value={{user, save}}>
    <header className="bg-slate-950 text-white">
      <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-5 px-5 py-5">
        <Brand/>
        <nav className="order-3 flex w-full gap-5 text-sm flex-wrap lg:order-none lg:w-auto">
          {links.map(([href, title]) => <Link key={href} href={href} aria-current={path === href ? "page" : undefined}
            className="border-b-2 border-transparent pb-1 aria-[current=page]:border-teal-300 aria-[current=page]:text-teal-300">{title}</Link>)}
        </nav>
        <button className="text-sm hover:text-teal-300" disabled={busy} onClick={exit}>
          {busy ? "Déconnexion…" : "Déconnexion"}
        </button>
      </div>
    </header>
    <main className="mx-auto max-w-7xl px-4 py-8 sm:px-8">
      {error && <p role="alert">{error}</p>}
      <section key={user.id} className={path.startsWith("/settings") || path === "/dashboard"
        ? "mx-auto max-w-2xl rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-10" : ""}>
        {children}
      </section>
    </main>
  </Session.Provider>;
}
