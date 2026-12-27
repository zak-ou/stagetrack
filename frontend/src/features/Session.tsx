"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { createContext, useContext, useEffect, useRef, useState } from "react";
import { Brand } from "../components/Brand";
import { Bell } from "./notifications/Center";
import { logout, personal, Profile } from "../services/session";

const Session = createContext<{user: Profile; save: (user: Profile) => void} | null>(null);
export function useSession() {
  const value = useContext(Session);
  if (!value) throw new Error("Session manquante");
  return value;
}

const groups = [
  { title: "Suivi", items: [
    ["/dashboard", "Dashboard", "M3 3h7v7H3zM14 3h7v4h-7zM3 14h7v7H3zM14 11h7v10h-7z"],
    ["/applications", "Candidatures", "M3 7h18v14H3zM8 7V4h8v3M3 12h18M10 12v2h4v-2"],
    ["/board", "Kanban", "M3 4h4v14H3zM10 4h4v9h-4zM17 4h4v16h-4z"],
    ["/calendar", "Calendrier", "M3 5h18v16H3zM3 10h18M8 3v4M16 3v4M8 15h2"],
    ["/reminders", "Rappels", "M12 5a8 8 0 1 0 .01 0M12 9v4l3 2M4 3l-2 2M20 3l2 2"],
  ]},
  { title: "Bibliothèque", items: [
    ["/companies", "Entreprises", "M4 21V3h11v18M15 9h5v12H2M8 7h3M8 11h3M8 15h3"],
    ["/offers", "Offres", "M5 3h14v18l-7-5-7 5z"],
    ["/documents", "Documents", "M5 3h9l5 5v13H5zM14 3v6h5M9 13h6M9 17h4"],
  ]},
  { title: "Paramètres", items: [
    ["/settings/profile", "Profil", "M12 3a4 4 0 1 0 .01 0M4 21v-2a8 6 0 0 1 16 0v2"],
    ["/settings/security", "Sécurité", "M12 2l8 3v6q0 7-8 11-8-4-8-11V5zM9 12l2 2 4-5"],
    ["/settings/extensions", "Extensions", "M3 4h6a3 3 0 1 1 6 0h5v6a3 3 0 1 0 0 6v5H3z"],
  ]},
];

function Navigation({ path, close }: { path: string; close?: () => void }) {
  return <nav aria-label="Espace personnel">
    {groups.map(group => <div key={group.title}>
      <p>{group.title}</p>
      {group.items.map(([href, label, icon]) =>
        <Link key={href} href={href} onClick={close}
          aria-current={path === href ? "page" : path.startsWith(href + "/") ? "location" : undefined}>
          <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor"
            strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d={icon}/>
          </svg>
          {label}
        </Link>)}
    </div>)}
  </nav>;
}

export function PrivateArea({ children }: { children: React.ReactNode }) {
  const path = usePathname();
  const menu = useRef<HTMLDialogElement>(null);
  const closeMenu = () => menu.current?.close();
  useEffect(() => { menu.current?.close(); }, [path]);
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

  if (!user) return <main className="workspace grid min-h-dvh place-items-center">
    {error ? <p role="alert">{error} <a href={path}>Réessayer</a></p> : "Vérification de la session…"}
  </main>;

  const current = groups.flatMap(group => group.items)
    .find(([href]) => path === href || path.startsWith(href + "/"));
  return <Session.Provider value={{user, save}}>
    <div className="workspace workspace-shell">
      <a className="workspace-skip" href="#workspace-main">Aller au contenu</a>
      <aside className="workspace-side">
        <Brand/>
        <Navigation path={path}/>
        <div className="workspace-user">
          <span aria-hidden="true">{user.firstName.slice(0,1)}{user.lastName.slice(0,1)}</span>
          <div className="min-w-0">
            <p className="truncate">{user.firstName} {user.lastName}</p>
            <small className="block truncate">{user.email}</small>
          </div>
        </div>
      </aside>
      <dialog ref={menu} className="workspace-menu" aria-label="Navigation">
        <div className="flex items-center justify-between">
          <Brand/>
          <button type="button" className="secondary" onClick={closeMenu}>Fermer</button>
        </div>
        <Navigation path={path} close={closeMenu}/>
      </dialog>
      <div className="min-w-0">
        <header className="workspace-top">
          <button className="workspace-toggle" aria-label="Ouvrir le menu" aria-haspopup="dialog"
            onClick={() => menu.current?.showModal()}>
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true">
              <path d="M3 6h18M3 12h18M3 18h18"/>
            </svg>
          </button>
          <p className="mr-auto truncate"><span>Mon espace &nbsp; / &nbsp; </span>{current?.[1] ?? "Notifications"}</p>
          <Bell/>
          <button className="workspace-exit" disabled={busy} onClick={exit}>
            {busy ? "Déconnexion…" : "Déconnexion"}
          </button>
        </header>
        <main id="workspace-main" tabIndex={-1}>
          {error && <p role="alert">{error}</p>}
          <section key={user.id} className={path.startsWith("/settings") ? "panel mx-auto max-w-2xl" : ""}>
            {children}
          </section>
        </main>
      </div>
    </div>
  </Session.Provider>;
}
