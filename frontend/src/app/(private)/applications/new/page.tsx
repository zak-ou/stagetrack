import { NewPage } from "../../../../features/tracking/RecordPage";

export default async function Page({searchParams}: {searchParams: Promise<{companyId?:string; offerId?:string}>}) {
  const {companyId, offerId} = await searchParams;
  return <NewPage kind="applications" companyId={companyId} offerId={offerId}/>;
}
