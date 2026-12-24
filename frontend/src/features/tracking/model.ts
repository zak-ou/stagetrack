export type Kind = "companies" | "offers" | "applications" | "contacts";
export type Item = { id: string; [key: string]: string };
export type Page = { items: Item[]; total: number; page: number; size: number };
export const paths = { companies: "companies", contacts: "contacts", offers: "job-offers", applications: "applications" };
export const titles = { companies: "Entreprises", contacts: "Contacts", offers: "Offres", applications: "Candidatures" };
export const createLabels = {
  companies: "Ajouter une entreprise", offers: "Ajouter une offre",
  applications: "Nouvelle candidature", contacts: "Ajouter un contact",
};
export const choices: Record<string, Record<string,string>> = {
  source: {LINKEDIN:"LinkedIn", INDEED:"Indeed", COMPANY_WEBSITE:"Site entreprise", OTHER:"Autre"},
  workMode: {UNSPECIFIED:"Non précisé", ONSITE:"Sur site", REMOTE:"À distance", HYBRID:"Hybride"},
  employmentType: {INTERNSHIP:"Stage", FULL_TIME:"Temps plein", PART_TIME:"Temps partiel", FREELANCE:"Freelance", APPRENTICESHIP:"Alternance", OTHER:"Autre"},
  priority: {LOW:"Basse", MEDIUM:"Moyenne", HIGH:"Haute"},
  applicationChannel: {EMAIL:"E-mail", LINKEDIN:"LinkedIn", COMPANY_WEBSITE:"Site entreprise", REFERRAL:"Cooptation", OTHER:"Autre"},
  status: {DRAFT:"Brouillon", APPLIED:"Envoyée", IN_REVIEW:"En examen", INTERVIEW:"Entretien", OFFER_RECEIVED:"Offre reçue", ACCEPTED:"Acceptée", REJECTED:"Refusée", WITHDRAWN:"Retirée"},
};
export const defaults: Record<string,string> = {
  source:"OTHER", workMode:"UNSPECIFIED", employmentType:"OTHER",
  priority:"MEDIUM", applicationChannel:"OTHER", status:"DRAFT",
};
export const badges: Record<string,string> = {
  DRAFT:"bg-slate-100 text-slate-700", APPLIED:"bg-blue-100 text-blue-800",
  IN_REVIEW:"bg-amber-100 text-amber-900", INTERVIEW:"bg-violet-100 text-violet-800",
  OFFER_RECEIVED:"bg-cyan-100 text-cyan-900", ACCEPTED:"bg-emerald-100 text-emerald-900",
  REJECTED:"bg-rose-100 text-rose-800", WITHDRAWN:"bg-stone-200 text-stone-800",
};
export const labels: Record<string,string> = {
  name:"Nom de l’entreprise", industry:"Secteur", website:"Site web", location:"Localisation",
  description:"Description", logoUrl:"URL du logo", firstName:"Prénom", lastName:"Nom",
  position:"Fonction", email:"Adresse e-mail", phone:"Téléphone", linkedInUrl:"Profil LinkedIn",
  notes:"Notes", companyId:"Entreprise", title:"Intitulé du poste", source:"Source", sourceUrl:"Lien original",
  employmentType:"Contrat", workMode:"Mode de travail", requiredSkills:"Compétences requises",
  publishedAt:"Date de publication", deadline:"Date limite", jobOfferId:"Offre associée",
  contactId:"Contact", status:"Statut", applicationChannel:"Canal", priority:"Priorité", appliedAt:"Date d’envoi",
  createdAt:"Création", updatedAt:"Dernière modification", companyName:"Entreprise",
};
export const fields: Record<Kind,string[]> = {
  companies:["name","industry","location","website","logoUrl","description"],
  contacts:["firstName","lastName","position","email","phone","linkedInUrl","notes"],
  offers:["companyId","title","source","sourceUrl","employmentType","workMode","location","requiredSkills","publishedAt","deadline","description"],
  applications:["companyId","title","jobOfferId","contactId","status","priority","applicationChannel","appliedAt","notes"],
};
export const filters: Record<Kind,string[]> = {
  companies:[], contacts:[], offers:["companyId","employmentType","workMode"],
  applications:["companyId","status","priority","employmentType"],
};
export const sorts: Record<Kind,string[]> = {
  companies:["name","location","industry"], contacts:["lastName","firstName"],
  offers:["title","companyName","deadline","publishedAt"], applications:["title","companyName","appliedAt","status","priority"],
};
export function date(value: string) {
  return value ? new Date(value.length === 10 ? value + "T12:00:00" : value).toLocaleDateString("fr-FR") : "—";
}
export function caption(item: Item) {
  return item.title || item.name || [item.firstName,item.lastName].join(" ");
}
export function web(key: string) {
  return key.endsWith("Url") || key === "website";
}
