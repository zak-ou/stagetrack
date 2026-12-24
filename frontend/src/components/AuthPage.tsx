import Link from "next/link";
import { Brand } from "./Brand";
import { AccountForm } from "./AccountForm";

export function AuthPage({ register = false, notice }: { register?: boolean; notice?: string }) {
  return <main className="grid min-h-dvh lg:grid-cols-[45%_55%]">
    <section className="relative flex flex-col overflow-hidden bg-slate-950 p-6 text-white lg:p-14">
      <Brand/>
      <div className="z-10 my-auto hidden py-24 lg:block">
        <p className="mb-6 text-xs font-bold tracking-[.24em] text-teal-300">VOTRE ESPACE PERSONNEL</p>
        <h2 className="text-5xl font-semibold leading-[1.1] tracking-tight xl:text-6xl">
          Vos candidatures,<br/><span className="text-teal-300">au même endroit.</span>
        </h2>
      </div>
      <svg aria-hidden viewBox="0 0 600 330" className="absolute inset-x-0 bottom-0 hidden w-full lg:block">
        {[0,1,2,3,4,5,6].map(i => <path key={i} d="M-40 232 H160 Q230 232 260 170 T360 108 H466 Q530 108 560 46 L620 -40"
          transform={`translate(0 ${i*18})`} stroke="currentColor" className="text-teal-300"
          strokeOpacity={i === 2 ? 1 : .2} strokeWidth="2" fill="none"/>)}
        <circle cx="390" cy="144" r="10" fill="#5eead4" stroke="#0f172a" strokeWidth="4"/>
      </svg>
    </section>
    <section className="mx-auto w-full max-w-[510px] self-center px-6 py-10 sm:px-10">
      <h1>{register ? "Créer un compte" : "Connexion"}</h1>
      <p className="mt-3 mb-8 text-slate-600">{register ? "Renseignez vos informations pour commencer." : "Accédez à votre espace StageTrack."}</p>
      {notice && <p role="status" className="mb-4">{notice}</p>}
      <AccountForm mode={register ? "register" : "login"}/>
      <p className="mt-7 text-center text-sm text-slate-600">
        {register ? "Déjà inscrit ? " : "Pas encore de compte ? "}
        <Link className="font-semibold text-teal-800 underline-offset-4 hover:underline" href={register ? "/login" : "/register"}>
          {register ? "Se connecter" : "Créer un compte"}
        </Link>
      </p>
    </section>
  </main>;
}
