import { CalendarScreen } from "../../../features/calendar/CalendarScreen";

export default async function Page({searchParams}:{searchParams:Promise<Record<string,string>>}) {
  const params = await searchParams;
  return <CalendarScreen key={JSON.stringify(params)} params={params}/>;
}
