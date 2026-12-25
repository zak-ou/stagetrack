import { Bar, BarChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { Count } from "../services/statistics";
import { colors, stages } from "../../board/services/cards";

export function ConversionFunnel({rows}: {rows:Count[]}) {
  const max = Math.max(...rows.map(r=>r.total),1);
  const data = rows.map(r=>({...r, label:stages[r.label], fill:colors[r.label], gap:(max-r.total)/2}));
  return <>
    <div className="grid grid-cols-[6.2rem_minmax(0,1fr)_2rem] gap-2">
      <div className="grid grid-rows-5 items-center text-xs">
        {data.map(r=><span key={r.label}>{r.label}</span>)}
      </div>
      <ResponsiveContainer width="100%" height={205}>
        <BarChart layout="vertical" data={data} margin={{top:0,bottom:0,left:0,right:0}}>
          <YAxis hide type="category" dataKey="label"/><XAxis hide type="number" domain={[0,max]}/>
          <Bar stackId="f" dataKey="gap" fill="transparent" isAnimationActive={false}/>
          <Bar stackId="f" dataKey="total" radius={5} isAnimationActive={false}/>
        </BarChart>
      </ResponsiveContainer>
      <div className="grid grid-rows-5 items-center text-right text-sm font-semibold">
        {data.map(r=><span key={r.label}>{r.total}</span>)}
      </div>
    </div>
    <p className="mt-4 text-xs text-slate-500">Une candidature compte une fois par étape enregistrée. Les étapes sautées ne sont pas déduites.</p>
  </>;
}

export function Ranking({rows}: {rows:Count[]}) {
  if (!rows.length) return <p className="text-sm text-slate-500">Aucun envoi sur cette période.</p>;
  return <ResponsiveContainer width="100%" height={Math.max(100,rows.length*40)}>
    <BarChart layout="vertical" data={rows} margin={{left:0,right:30,top:0,bottom:0}}>
      <XAxis type="number" hide allowDecimals={false}/>
      <YAxis dataKey="label" type="category" width={108} tickLine={false} axisLine={false}
        fontSize={12} tickFormatter={(s:string)=>s.length>16 ? s.slice(0,15)+"…" : s}/>
      <Tooltip cursor={{fill:"#f1f5f9"}}/>
      <Bar dataKey="total" name="Candidatures" fill="#0d9488" radius={[0,5,5,0]} maxBarSize={21}
        label={{position:"right",fontSize:12}} isAnimationActive={false}/>
    </BarChart>
  </ResponsiveContainer>;
}
