import { useEffect, useState } from "react";
import { statistics } from "../services/statistics";

type Data = Awaited<ReturnType<typeof statistics>>;
export function useDashboard(query:string) {
  const [version, retry] = useState(0);
  const [result,set] = useState<{key:string; data?:Data; error?:boolean}>();
  const key = query+"#"+version;
  useEffect(()=>{
    if (!query) return;
    let live = true;
    statistics(query).then(data=>{if(live) set({data,key});})
      .catch(()=>{if(live) set({error:true,key});});
    return ()=>{live=false;};
  },[query,key]);
  return {...(result?.key===key ? result : undefined), retry:()=>retry(n=>n+1)};
}
