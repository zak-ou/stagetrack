import { AuthPage } from "../../components/AuthPage";

export default async function LoginPage({ searchParams }: {searchParams: Promise<Record<string,string>>}) {
  const params = await searchParams;
  return <AuthPage notice={params.created ? "Compte créé. Connectez-vous." :
    params.changed ? "Mot de passe modifié. Reconnectez-vous." : undefined}/>;
}
