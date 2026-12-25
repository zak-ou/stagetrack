import { api } from "../../services/session";

export type Page<T> = { items:T[]; total:number; page:number; size:number };
export type EventData = {
  id:string; updatedAt:string; title:string; description?:string; type:string; status:string; startAt:string; endAt:string;
  applicationId?:string; jobOfferId?:string; allDay:boolean; meetingUrl?:string; location?:string;
  interviewType?:string; mode?:string;
};
export type Reminder = {
  id:string; eventId:string; channel:string; remindAt:string; status:string; retryCount:number;
};
export type Deadline = { id:string; title:string; companyName:string; deadline:string };
export const kinds:Record<string,string> = {
  INTERVIEW:"Entretien", FOLLOW_UP:"Relance", APPLICATION_DEADLINE:"Échéance", PERSONAL:"Personnel",
};
export const colors:Record<string,string> = {
  INTERVIEW:"#6d49ba", FOLLOW_UP:"#0f766e", APPLICATION_DEADLINE:"#b45309", PERSONAL:"#2563eb",
};
export const states:Record<string,string> = {SCHEDULED:"Planifié",COMPLETED:"Terminé",CANCELLED:"Annulé"};
export const delivery:Record<string,string> = {
  PENDING:"En attente",PROCESSING:"Traitement",SENT:"Envoyé",FAILED:"Échec",CANCELLED:"Annulé",
};
export const localDateTime = (date:Date) =>
  new Date(date.getTime()-date.getTimezoneOffset()*60000).toISOString().slice(0,16);
export const day = (date:Date) => localDateTime(date).slice(0,10);
export function addDays(date:Date, days:number) {
  const next = new Date(date);
  next.setDate(next.getDate()+days);
  return next;
}
export function display(instant:string, allDay=false) {
  return new Date(instant).toLocaleString("fr-FR",{dateStyle:"medium",timeStyle:allDay?undefined:"short"});
}
export const zone = () => Intl.DateTimeFormat().resolvedOptions().timeZone;

export async function allPages<T>(url:string) {
  const rows:T[] = [];
  for(let page=0;;page++) {
    const part = await api<Page<T>>(url+"&size=100&page="+page);
    rows.push(...part.items);
    if (!part.items.length || rows.length >= part.total) return rows;
  }
}
