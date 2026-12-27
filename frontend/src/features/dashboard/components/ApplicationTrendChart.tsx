import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { Week } from "../services/statistics";

function series(rows:Week[]) {
  if (!rows.length) return [];
  const totals = new Map(rows.map(row=>[row.week,row.total]));
  const points = [];
  const end = Date.parse(rows[rows.length-1].week);
  for(let time=Date.parse(rows[0].week); time<=end; time+=604800000) {
    const date = new Date(time);
    points.push({
      monday:date.toLocaleDateString("fr-FR",{timeZone:"UTC",day:"numeric",month:"short",year:"2-digit"}),
      total:totals.get(date.toISOString().slice(0,10)) ?? 0,
    });
  }
  return points;
}

export function ApplicationTrendChart({rows}: {rows:Week[]}) {
  return <ResponsiveContainer width="100%" height={220}>
    <AreaChart data={series(rows)} margin={{top:12,right:18,left:-24,bottom:4}}>
      <defs><linearGradient id="aqua" x1="0" x2="0" y1="0" y2="1">
        <stop offset="0%" stopColor="#3ecf8e" stopOpacity=".35"/><stop offset="100%" stopColor="#3ecf8e" stopOpacity=".02"/>
      </linearGradient></defs>
      <CartesianGrid vertical={false} strokeDasharray="4 4"/>
      <XAxis dataKey="monday" fontSize={11} axisLine={false} tickLine={false} minTickGap={18} padding={{left:12,right:12}}/>
      <YAxis allowDecimals={false} fontSize={12} axisLine={false} tickLine={false}/>
      <Tooltip/>
      <Area name="Candidatures" dataKey="total" stroke="#51dfa0" strokeWidth={3} fill="url(#aqua)"
        dot={{fill:"#51dfa0",r:4}} isAnimationActive={false}/>
    </AreaChart>
  </ResponsiveContainer>;
}
