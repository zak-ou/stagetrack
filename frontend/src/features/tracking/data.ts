import { useEffect, useState } from "react";
import { api } from "../../services/session";
import { Item, Page } from "./model";

export function useData<T>(url: string, revision = 0): { data?: T; error?: string } {
  const key = url + "#" + revision;
  const [result, set] = useState<{key: string; data?: T; error?: string}>();
  useEffect(() => {
    if (!url) return;
    let live = true;
    api<T>(url).then(data => { if (live) set({key, data}); })
      .catch(e => { if (live) set({key, error:e.message}); });
    return () => { live = false; };
  }, [key, url]);
  return result?.key === key ? result : {};
}

// Reference lists use the same bounded API pages as the tables.
export function useOptions(url: string): { rows: Item[]; error?: string } | undefined {
  const [state, set] = useState<{url: string; rows: Item[]; error?: string}>();
  useEffect(() => {
    if (!url) return;
    let live = true;
    async function load() {
      const rows: Item[] = [];
      for (let page = 0; live; page++) {
        const part = await api<Page>(url + "&size=100&page=" + page);
        rows.push(...part.items);
        if (!part.items.length || rows.length >= part.total) break;
      }
      if (live) set({url, rows});
    }
    load().catch(e => { if (live) set({url, rows:[], error:e.message}); });
    return () => { live = false; };
  }, [url]);
  return !url ? {rows:[]} : state?.url === url ? state : undefined;
}
