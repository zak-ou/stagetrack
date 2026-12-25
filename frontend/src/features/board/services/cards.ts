import { api } from "../../../services/session";
import { choices } from "../../tracking/model";

export type Card = {
  id: string; title: string; companyName: string; companyId: string; logoUrl: string | null;
  employmentType: string | null; appliedAt: string | null; priority: string;
  status: string; allowedStatuses: string[];
};

export const stages = {...choices.status, IN_REVIEW:"En cours d’examen"} as Record<string,string>;
export const colors: Record<string,string> = {
  DRAFT:"#64748b", APPLIED:"#2563eb", IN_REVIEW:"#d97706", INTERVIEW:"#8251ce",
  OFFER_RECEIVED:"#0891b2", ACCEPTED:"#059669", REJECTED:"#e05263", WITHDRAWN:"#78716c",
};

export async function fetchCards(signal: AbortSignal) {
  const cards = new Map<string, Card>();
  for (let page = 0; !signal.aborted; page++) {
    const result = await api<{items: Card[]; total: number}>("applications?view=board&size=100&page="+page);
    result.items.forEach(item => cards.set(item.id, item));
    if (!result.items.length || (page+1)*100 >= result.total) break;
  }
  return [...cards.values()];
}

export function updateStatus(id: string, status: string) {
  return api<Pick<Card,"status"|"allowedStatuses"|"appliedAt">>("applications/"+id+"/status","PATCH",{status});
}
