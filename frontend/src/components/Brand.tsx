import Link from "next/link";

export function Brand() {
  return <Link className="inline-flex items-center gap-2 text-xl font-semibold tracking-tight" href="/">
    <svg aria-hidden="true" width="32" height="32" viewBox="0 0 32 32" fill="none">
      <path d="M3 25V15L13 5H23L3 25Z" fill="#26966c"/>
      <path d="M9 27L29 7V17L19 27H9Z" fill="#47e69f"/>
    </svg>
    StageTrack
  </Link>;
}
