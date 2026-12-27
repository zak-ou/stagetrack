import Link from "next/link";
import { Brand } from "../components/Brand";
import { ProductPreview } from "../components/ProductPreview";
import { getJson } from "../services/http";

export const dynamic = "force-dynamic";

const features = [
  ["Candidatures", "Suivez chaque poste dans votre tableau Kanban, du brouillon à la réponse finale.", "M3 4H21V20H3ZM9 4V20M15 4V20"],
  ["Entreprises", "Rassemblez vos contacts et retrouvez vos échanges avec chaque recruteur.", "M4 21V3H15V21M15 9H20V21H2M7 8H12M7 12H12M7 16H12"],
  ["Offres", "Conservez les annonces, leur lien et les dates limites de candidature.", "M3 7H21V20H3ZM8 7V4H16V7M3 12H21M10 12V14H14V12"],
  ["Calendrier", "Planifiez vos entretiens et gardez vos rendez-vous en vue.", "M3 5H21V21H3ZM3 10H21M8 3V7M16 3V7"],
  ["Documents", "Retrouvez la version du CV et de la lettre envoyée pour chaque poste.", "M5 3H14L19 8V21H5ZM14 3V8H19M8 12H16M8 16H14"],
  ["Rappels", "Choisissez quand relancer un recruteur et recevez une notification.", "M4 18H20L18 14V9A6 6 0 0 0 6 9V14ZM10 21H14"],
  ["Statistiques", "Comparez vos résultats par période et suivez votre taux de réponse.", "M3 20H21M6 16V10M12 16V4M18 16V7"],
];

function Diagram({ index, path }: { index: number; path: string }) {
  return <svg className="diagram" aria-hidden="true" viewBox="0 0 280 230" fill="none">
    <defs>
      <linearGradient id={`face${index}`} x2="1" y2="1">
        <stop stopColor="#323633"/><stop offset="1" stopColor="#141615"/>
      </linearGradient>
    </defs>
    <g stroke="#303431">
      {Array.from({length: 13}, (_, i) => <path key={i} d={`M-50 ${i*24-115}l380 190 M-50 ${i*24+75}l380 -190`}/>)}
    </g>
    <path d="M0 166L140 96L280 166M140 96V0" stroke="#52d79a" strokeDasharray="3 5"/>
    {[60,40,20,0].slice(index ? 1 : 0).map(offset => <g key={offset} transform={`translate(0 ${offset})`}>
      <path d="M48 89L140 43L232 89V99L140 145L48 99Z" fill="#121514" stroke="#515853"/>
      <path d="M48 89L140 43L232 89L140 135Z" fill={`url(#face${index})`} stroke={offset ? "#636b66" : "#62d79d"}/>
      <path d="M140 135V145" stroke="#707771"/>
    </g>)}
    <path d={path} transform="matrix(2.4 1.2 -2.4 1.2 140 60)" stroke="#62e5aa" strokeWidth="1.5" strokeLinejoin="round"/>
  </svg>;
}

export default async function Home() {
  const health = await getJson<{ status: string }>("/actuator/health").catch(() => null);
  const online = health?.status === "UP";


  return <div className="landing">
    <a className="sr-only focus:not-sr-only" href="#main">Aller au contenu</a>
    <header>
      <nav aria-label="Navigation principale">
        <Brand/>
        <div className="sections">
          <a href="#produits">Fonctionnalités</a>
          <a href="#apercu">Aperçu</a>
        </div>
        <Link className="tour" href="/login">Se connecter</Link>
        <Link href="/register" className="primary">Créer un compte</Link>
      </nav>
    </header>
    <main id="main">
      <section className="intro">
        <div>
          <h1>Vos candidatures,<br/><span>au même endroit.</span></h1>
          <p>Enregistrez vos offres de stage et d’emploi. Organisez vos candidatures, préparez vos entretiens et planifiez vos relances dans StageTrack.</p>
        </div>
        <div className="actions">
          <Link className="primary" href="/register">Créer mon espace</Link>
          <a className="tour" href="#apercu">Découvrir le Kanban</a>
        </div>
      </section>
      <section id="produits" aria-label="Fonctionnalités">
        {features.map(([title, description, path], index) =>
          <a key={title} className="product" href={index === 0 ? "#apercu" : ["/board", "/companies", "/offers", "/calendar", "/documents", "/reminders", "/dashboard"][index]}>
            <div>
              <h2><svg width="20" height="20" aria-hidden="true" viewBox="0 0 24 24" fill="none"
                stroke="currentColor" strokeWidth="1.5" strokeLinejoin="round"><path d={path}/></svg>{title}</h2>
              <p>{description}</p>
              {index === 0 && <ul><li>Glisser-déposer</li><li>Historique des changements</li><li>Filtres par priorité</li></ul>}
            </div>
            <Diagram index={index} path={path}/>
          </a>)}
      </section>
      <ProductPreview/>
      <section className="closing">
        <h2>Prêt à suivre <span>votre prochaine candidature ?</span></h2>
        <Link className="primary" href="/register">Créer un compte</Link>
      </section>
    </main>
    <footer><span><i style={{background:online ? "#47e69f" : "#edbd78"}}/>{online ? "API connectée" : "API indisponible"}</span>
      <a href="/">Actualiser</a>
    </footer>
  </div>;
}
