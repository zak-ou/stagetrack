import { api } from "../../../services/session";

export type Count = {label: string; total: number};
export type Week = {week: string; total: number};
export type Activity = {
  kind: "STATUS" | "APPLICATION" | "OFFER" | "COMPANY";
  id: string; title: string; occurredAt: string; previousStatus?: string; newStatus?: string; correction: boolean;
};
export const indicators = {
  active:"Actives", sent:"Envoyées", pending:"En attente", interviews:"Entretiens", offers:"Offres reçues",
  accepted:"Acceptées", rejected:"Refusées", responseRate:"Taux de réponse", acceptanceRate:"Taux d’acceptation",
};
type Summary = Record<keyof typeof indicators,number> & {total:number};

export async function statistics(query: string) {
  const get = <T,>(path:string) => api<T>("dashboard/"+path+"?"+query);
  const [summary, statuses, trends, contracts, companies, funnel, activity] = await Promise.all([
    get<Summary>("summary"),get<Count[]>("status-distribution"),get<Week[]>("application-trends"),
    get<Count[]>("employment-types"),get<Count[]>("top-companies"),get<Count[]>("conversion-funnel"),
    get<Activity[]>("recent-activity"),
  ]);
  return {summary, statuses, trends, contracts, companies, funnel, activity};
}
