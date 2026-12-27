"use client";

import { useState } from "react";

const example = [
  { stage: "Envoyée", color: "#93bafa", company: "Forma", job: "Designer produit", detail: "Stage · Paris", action: "Relance le 12 juin" },
  { stage: "Entretien", color: "#edbd78", company: "Orbit", job: "Développeur web", detail: "Alternance · Lyon", action: "Visio le 14 juin" },
  { stage: "Offre reçue", color: "#53dca1", company: "Nacre", job: "Analyste de données", detail: "CDI · Nantes", action: "Réponse avant le 18 juin" },
];


const views = ["Kanban", "Calendrier", "Entreprises"];

export function ProductPreview() {
  const [view, setView] = useState(0);
  return <section id="apercu" className="preview">
    <h2>Un espace, <span>plusieurs façons de suivre vos démarches.</span></h2>
    <div role="group" aria-label="Vue de démonstration">
      {views.map((label, index) => <button key={label} aria-pressed={index === view}
        onClick={() => setView(index)}>{label}</button>)}
    </div>
    <figure>
      <figcaption><strong>{views[view]}</strong><span>Exemple · Données fictives</span></figcaption>
      <div className="lanes" aria-live="polite">
        {example.map(item => <section key={item.stage}>
          <h3><i style={{ background: item.color }}/>{[item.stage, item.action, item.company][view]}</h3>
          <article>
            <div><b style={{color:item.color}}>{item.company[0]}</b>{view === 2 ? item.stage : item.company}</div>
            <h4>{item.job}</h4>
            <p>{item.detail}</p>
            <footer>{view === 1 ? item.stage : item.action}</footer>
          </article>
        </section>)}
      </div>
    </figure>
  </section>;
}
