import { RecordPage } from "../../../../features/tracking/RecordPage";

export default async function Page({params}: {params: Promise<{id:string}>}) {
  return <RecordPage kind="companies" id={(await params).id}/>;
}
