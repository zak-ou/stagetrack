export function StatCard({label,value,color,percent}: {label:string; value:number; color:string; percent:boolean}) {
  return <div className="min-w-0 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
    <dt className="flex items-center gap-2 text-sm font-medium text-slate-600">
      <span className="size-2 flex-none rounded-full" style={{backgroundColor:color}}/>{label}
    </dt>
    <dd className="mt-2 text-3xl font-bold tracking-tight tabular-nums">
      {value.toLocaleString("fr-FR")}{percent && <span className="ml-1 text-lg">%</span>}
    </dd>
  </div>;
}
