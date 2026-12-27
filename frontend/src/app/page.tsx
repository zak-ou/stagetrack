import Link from "next/link";
import { Brand } from "../components/Brand";
import { getJson } from "../services/http";

export const dynamic = "force-dynamic";

const example = [
  { stage: "Envoyée", color: "#93bafa", company: "Forma", job: "Designer produit", detail: "Stage · Paris", action: "Relance le 12 juin" },
  { stage: "Entretien", color: "#edbd78", company: "Orbit", job: "Développeur web", detail: "Alternance · Lyon", action: "Visio le 14 juin" },
  { stage: "Offre reçue", color: "#53dca1", company: "Nacre", job: "Analyste de données", detail: "CDI · Nantes", action: "Réponse avant le 18 juin" },
];

export default async function Home() {
  const health = await getJson<{ status: string }>("/actuator/health").catch(() => null);
  const online = health?.status === "UP";

  return <div className="landing">
    <header>
      <nav aria-label="Navigation principale">
        <Brand/>
        <Link href="/login">Se connecter</Link>
        <Link href="/register" className="primary">Créer un compte</Link>
      </nav>
    </header>
    <main>
      <section className="intro">
        <h1>Vos candidatures,<br/><span>au même endroit.</span></h1>
        <p>Gardez vos offres, vos CV et vos échanges à portée de main. Suivez chaque candidature du premier envoi à la réponse finale.</p>
        <div>
          <Link className="primary" href="/register">Créer mon espace <span aria-hidden="true">↗</span></Link>
          <a className="tour" href="#apercu">Découvrir le Kanban ↓</a>
        </div>
      </section>
      <figure id="apercu">
        <figcaption><strong>Mes candidatures</strong><span>Exemple de tableau Kanban</span></figcaption>
        <div className="lanes">
          {example.map(item => <section key={item.stage}>
            <h2><i style={{ background: item.color }}/>{item.stage}</h2>
            <article>
              <div><b style={{color:item.color}}>{item.company[0]}</b>{item.company}</div>
              <h3>{item.job}</h3>
              <p>{item.detail}</p>
              <footer>{item.action}</footer>
            </article>
          </section>)}
        </div>
      </figure>
      <section className="benefits" aria-label="Fonctionnalités">
        <div><h2>Offres et contacts</h2><p>Retrouvez le lien de chaque annonce et les coordonnées du recruteur dans votre espace.</p></div>
        <div><h2>Calendrier et rappels</h2><p>Planifiez vos entretiens et choisissez quand recevoir un rappel pour vos relances.</p></div>
        <div><h2>CV et lettres</h2><p>Retrouvez la version exacte du document envoyée à chaque entreprise.</p></div>
      </section>
    </main>
    <footer><span><i style={{background:online ? "#47e69f" : "#edbd78"}}/>{online ? "API connectée" : "API indisponible"}</span>
      <a href="/">Actualiser</a>
    </footer>
  </div>;
}
