import { Workspace } from "../../../../features/ai/Workspace";

export default async function Page({ searchParams }: { searchParams: Promise<Record<string, string>> }) {
  const params = await searchParams;
  return <Workspace key={JSON.stringify(params)} mode="generate" params={params} />;
}
