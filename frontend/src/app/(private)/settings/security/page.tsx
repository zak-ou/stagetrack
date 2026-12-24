import { AccountForm } from "../../../../components/AccountForm";

export default function SecurityPage() {
  return <>
    <h1>Sécurité</h1>
    <p className="my-6 text-slate-600">Modifier votre mot de passe déconnectera tous vos appareils.</p>
    <AccountForm mode="security"/>
  </>;
}
