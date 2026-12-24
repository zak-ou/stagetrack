import Link from "next/link";

export function Brand() {
  return <Link className="inline-flex items-center gap-3 text-xl font-bold tracking-tight" href="/">
    <span aria-hidden className="grid size-10 place-items-center rounded-xl bg-teal-300 text-2xl text-slate-950">↗</span>
    StageTrack
  </Link>;
}
