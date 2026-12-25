import { Pie, PieChart, ResponsiveContainer, Tooltip } from "recharts";
import { Count } from "../services/statistics";
import { colors, stages } from "../../board/services/cards";

export function StatusChart({rows}: {rows:Count[]}) {
  const data = rows.map(row=>({...row, label:stages[row.label], fill:colors[row.label]}));
  return <div className="flex flex-wrap items-center justify-around gap-4">
    <div className="relative h-48 w-48">
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie data={data} dataKey="total" nameKey="label" innerRadius={64} outerRadius={90}
            startAngle={90} endAngle={-270} isAnimationActive={false}/>
          <Tooltip/>
        </PieChart>
      </ResponsiveContainer>
      <strong className="pointer-events-none absolute inset-0 grid place-items-center text-3xl">
        {data.reduce((sum,row)=>sum+row.total,0)}
      </strong>
    </div>
    <ul className="min-w-40 grow space-y-2 text-sm">
      {data.map(row=><li className="flex items-center gap-2" key={row.label}>
        <span className="size-2 rounded-full" style={{backgroundColor:row.fill}}/>{row.label}
        <b className="ml-auto">{row.total}</b>
      </li>)}
    </ul>
  </div>;
}
