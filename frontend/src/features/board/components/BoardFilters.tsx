import { choices } from "../../tracking/model";
import { Card } from "../services/cards";

export const blank = {title:"",companyId:"",employmentType:"",priority:"",from:"",to:""};
type Filters = typeof blank;

export function matches(card:Card, f:Filters) {
  return (!f.companyId || card.companyId === f.companyId) &&
    (!f.priority || card.priority === f.priority) &&
    (!f.employmentType || (card.employmentType ?? "SPONTANEOUS") === f.employmentType) &&
    (!f.from || (card.appliedAt && card.appliedAt >= f.from)) &&
    (!f.to || (card.appliedAt && card.appliedAt <= f.to)) &&
    card.title.toLocaleLowerCase("fr").includes(f.title.trim().toLocaleLowerCase("fr"));
}

export function BoardFilters({cards, filters, change}: {
  cards:Card[]; filters:Filters; change:(next:Filters)=>void;
}) {
  const companies = new Map(cards.map(c=>[c.companyId,c.companyName]));
  function props(key:keyof Filters) {
    return {value:filters[key], onChange:(e:React.ChangeEvent<HTMLInputElement|HTMLSelectElement>) =>
      change({...filters,[key]:e.target.value})};
  }
  return <div className="filter-grid">
    <label>Intitulé<input type="search" placeholder="Rechercher un poste" {...props("title")}/></label>
    <label>Entreprise<select {...props("companyId")}><option value="">Toutes</option>
      {[...companies].sort((a,b)=>a[1].localeCompare(b[1])).map(([id,name])=>
        <option key={id} value={id}>{name}</option>)}</select></label>
    <label>Contrat<select {...props("employmentType")}><option value="">Tous</option>
      {Object.entries(choices.employmentType).map(([id,name])=><option key={id} value={id}>{name}</option>)}
      <option value="SPONTANEOUS">Spontanée</option></select></label>
    <label>Priorité<select {...props("priority")}><option value="">Toutes</option>
      {Object.entries(choices.priority).map(([id,name])=><option key={id} value={id}>{name}</option>)}</select></label>
    <label>Envoi du<input type="date" {...props("from")}/></label>
    <label>Au<input type="date" {...props("to")}/></label>
    <button type="button" className="secondary" onClick={()=>change(blank)}>Effacer</button>
  </div>;
}
