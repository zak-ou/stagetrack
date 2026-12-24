"use client";

import { AccountForm } from "../../../../components/AccountForm";
import { useSession } from "../../../../features/Session";

export default function ProfilePage() {
  const { user, save } = useSession();
  return <>
    <h1 className="mb-8">Mon profil</h1>
    <AccountForm mode="profile" user={user} saved={save}/>
  </>;
}
