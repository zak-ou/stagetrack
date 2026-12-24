import { RecordPage } from "../../../../features/tracking/RecordPage";

export default async function Page({params}: {params: Promise<{id:string}>}) {
  return <RecordPage kind="offers" id={(await params).id}/>;
}
