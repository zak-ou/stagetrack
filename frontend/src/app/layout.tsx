import "./globals.css";

export const metadata = { title: "StageTrack" };

export default function Layout({ children }: { children: React.ReactNode }) {
  return <html lang="fr"><body>{children}</body></html>;
}
