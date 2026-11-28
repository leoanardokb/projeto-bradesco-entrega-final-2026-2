import type { Metadata, Viewport } from "next";
import { TopBar } from "@/components/TopBar";
import { AuthProvider } from "@/components/AuthProvider";
import { ProtectedExtras } from "@/components/ProtectedExtras";
import "./globals.css";

export const metadata: Metadata = {
  title: "Bradesco · financiamentos",
  description: "Simulação, aprovação, contrato e cobrança de financiamentos de veículos e imóveis.",
};

export const viewport: Viewport = {
  colorScheme: "dark",
  themeColor: "#0C0D11",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="pt-BR" suppressHydrationWarning>
      <head><script dangerouslySetInnerHTML={{__html:`try{document.documentElement.dataset.theme=localStorage.getItem('bradesco.theme')==='light'?'light':'dark'}catch(e){document.documentElement.dataset.theme='dark'}`}} /></head>
      <body className="font-sans">
        <AuthProvider>
          <TopBar />
          <main className="px-6 py-10 pb-6 sm:px-10 sm:pb-28">
            <div className="mx-auto max-w-content">{children}</div>
          </main>
          <ProtectedExtras />
        </AuthProvider>
      </body>
    </html>
  );
}
