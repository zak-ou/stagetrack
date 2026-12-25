import { useEffect, useRef, useState } from "react";
import { Card, fetchCards, stages, updateStatus } from "../services/cards";

export function useBoard() {
  const [cards, setCards] = useState<Card[]>();
  const [revision, setRevision] = useState(0);
  const [notice, notify] = useState("");
  const [error, fail] = useState("");
  const [saving, setSaving] = useState(false);
  const lock = useRef(false);

  useEffect(() => {
    const controller = new AbortController();
    fetchCards(controller.signal).then(rows => {
      if (!controller.signal.aborted) setCards(rows);
    }).catch(() => { if (!controller.signal.aborted) fail("Chargement des candidatures impossible."); });
    return () => controller.abort();
  }, [revision]);

  async function move(id: string, status: string) {
    if (lock.current || !cards) return;
    const card = cards.find(row => row.id === id);
    if (!card || card.status === status) return;
    notify("");
    if (!card.allowedStatuses.includes(status)) {
      fail("Transition impossible. Pour corriger une erreur, ouvrez la fiche.");
      return;
    }
    lock.current = true;
    setSaving(true);
    fail("");
    const patch = (values: Partial<Card>) => setCards(rows => rows?.map(row =>
      row.id === id ? {...row, ...values} : row));
    patch({status});
    try {
      const saved = await updateStatus(id,status);
      patch({status:saved.status,allowedStatuses:saved.allowedStatuses,appliedAt:saved.appliedAt});
      notify(card.title+" · "+stages[saved.status]);
    } catch {
      setCards(cards);
      fail("Déplacement annulé. La carte a retrouvé sa colonne précédente.");
    } finally {
      lock.current = false;
      setSaving(false);
    }
  }

  return {cards, saving, move, notice, error, clear:()=>{fail("");notify("");},
    reload:()=>{setCards(undefined); fail(""); notify(""); setRevision(n=>n+1);}};
}
