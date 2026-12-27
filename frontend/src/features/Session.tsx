"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { createContext, useContext, useEffect, useState } from "react";
import { Brand } from "../components/Brand";
import { Bell } from "./notifications/Center";
import { logout, personal, Profile } from "../services/session";

const Session = createContext<{user: Profile; save: (user: Profile) => void} | null>(null);
export function useSession() {
  const value = useContext(Session);
  if (!value) throw new Error("Session manquante");
  return value;
}

const links = [
  ["/dashboard", "Dashboard"], ["/board", "Kanban"], ["/calendar","Calendrier"], ["/reminders","Rappels"], ["/companies", "Entreprises"], ["/offers", "Offres"],
  ["/applications", "Candidatures"], ["/documents","Documents"], ["/settings/extensions","Extensions"], ["/settings/profile", "Profil"], ["/settings/security", "Sécurité"],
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
    <header className="workspace-bar">
      <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-4 py-4 sm:px-8">
        <Brand/>
        <nav aria-label="Espace personnel" className="order-3 w-full">
          {links.map(([href, title]) => <Link key={href} href={href} aria-current={path === href ? "page" : path.startsWith(href + "/") ? "location" : undefined}
            ref={node => {
              if (node && node.hasAttribute("aria-current") && node.parentElement) {
                const nav = node.parentElement;
                if (nav.scrollWidth > nav.clientWidth) {
                  nav.scrollLeft = node.getBoundingClientRect().left - nav.getBoundingClientRect().left + nav.scrollLeft - 16;
                }
              }
            }}>{title}</Link>)}
        </nav>
        <div className="flex items-center gap-4"><Bell/>
        <button className="text-sm hover:text-teal-300" disabled={busy} onClick={exit}>
          {busy ? "Déconnexion…" : "Déconnexion"}
        </button></div>
      </div>
    </header>
    <main className="mx-auto max-w-7xl px-4 py-8 sm:px-8">
      {error && <p role="alert">{error}</p>}
      <section key={user.id} className={path.startsWith("/settings")
        ? "mx-auto max-w-2xl rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-10" : ""}>
        {children}
      </section>
    </main>
  </Session.Provider>;
}
