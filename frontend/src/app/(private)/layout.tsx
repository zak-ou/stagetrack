import { PrivateArea } from "../../features/Session";

export default function Layout({ children }: { children: React.ReactNode }) {
  return <PrivateArea>{children}</PrivateArea>;
}
