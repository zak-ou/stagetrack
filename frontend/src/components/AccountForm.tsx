"use client";

import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import { login, logout, personal, Profile, register } from "../services/session";

const actions = {
  login: "Se connecter", register: "Créer mon compte",
  profile: "Enregistrer les modifications", security: "Modifier le mot de passe",
};

export function AccountForm({ mode, user, saved }: {
  mode: keyof typeof actions; user?: Profile; saved?: (profile: Profile) => void;
}) {
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const creating = mode === "register";
  const changing = mode === "security";
  const names = creating || mode === "profile";

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    setError(""); setNotice("");
    const data = Object.fromEntries(new FormData(event.currentTarget)) as Record<string, string>;
    for (const key of ["firstName", "lastName", "email"]) {
      if (key in data && !(data[key] = data[key].trim())) return setError("Complétez tous les champs.");
    }
    const password = data.newPassword ?? data.password;
    if (password && new TextEncoder().encode(password).length > 72) {
      return setError("Le mot de passe dépasse 72 octets UTF-8.");
    }
    if (changing || creating) {
      if (password !== data.confirm) return setError("Les mots de passe ne correspondent pas.");
      if (!password.trim()) return setError("Choisissez un mot de passe valide.");
      if (password === data.currentPassword) return setError("Choisissez un mot de passe différent.");
      delete data.confirm;
    }
    setBusy(true);
    try {
      if (creating) {
        await register(data);
        router.replace("/login?created=1");
      } else if (changing) {
        await personal("/password", data);
        await logout().catch(() => undefined);
        window.location.replace("/login?changed=1");
      } else if (mode === "profile") {
        saved?.(await personal<Profile>("", data));
        setNotice("Profil enregistré.");
      } else {
        await login(data);
        if(new URLSearchParams(location.search).get("extension")==="1") window.location.replace("/settings/extensions?connect=1");
        else router.replace("/dashboard");
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : "Impossible de continuer.");
    } finally { setBusy(false); }
  }

  return <form method="post" onSubmit={submit} className="grid gap-5">
    {names && <div className="grid gap-4 sm:grid-cols-2">
      <label>Prénom<input name="firstName" required maxLength={80} autoComplete="given-name" defaultValue={user?.firstName}/></label>
      <label>Nom<input name="lastName" required maxLength={80} autoComplete="family-name" defaultValue={user?.lastName}/></label>
    </div>}
    {!changing && <label>Adresse e-mail<input required name="email" type="email" autoComplete="email"
      placeholder="vous@exemple.fr" maxLength={254} defaultValue={user?.email}/></label>}
    {changing && <label>Mot de passe actuel<input required name="currentPassword" type="password" autoComplete="current-password"/></label>}
    {mode !== "profile" && <label>{changing ? "Nouveau mot de passe" : "Mot de passe"}
      <input required name={changing ? "newPassword" : "password"} type="password" maxLength={72}
        minLength={creating || changing ? 12 : 1} autoComplete={creating || changing ? "new-password" : "current-password"}/>
      {(creating || changing) && <small>Au moins 12 caractères, 72 octets maximum.</small>}
    </label>}
    {(creating || changing) && <label>Confirmer le mot de passe
      <input required name="confirm" type="password" autoComplete="new-password"/>
    </label>}
    {error && <p role="alert">{error}</p>}
    {notice && <p role="status">{notice}</p>}
    <button disabled={busy} className="primary">{busy ? "En cours…" : actions[mode]}</button>
  </form>;
}
