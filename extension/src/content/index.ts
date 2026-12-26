import { extract } from "../extractors";
// Isolated world only. The worker reads and clears this value after injection.
Object.assign(globalThis, { stageTrackJob: extract(document, location.href) });
