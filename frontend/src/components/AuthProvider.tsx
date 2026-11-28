"use client";

import { Fragment, createContext, useCallback, useContext, useEffect, useState } from "react";
import { usePathname, useRouter } from "next/navigation";
import { apagarTokenLocal, consultarConta, entrarConta, guardarTokenLocal, obterTokenLocal, sairConta } from "@/lib/api";
import type { ContaUsuario } from "@/lib/types";

type AuthContextValue = {
  usuario: ContaUsuario | null;
  carregando: boolean;
  entrar: (email: string, senha: string) => Promise<void>;
  sair: () => Promise<void>;
  atualizarConta: () => Promise<void>;
};

const AuthContext = createContext<AuthContextValue | null>(null);
const rotasPublicas = ["/login", "/cadastro"];

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth deve ser utilizado dentro de AuthProvider");
  return context;
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [usuario, setUsuario] = useState<ContaUsuario | null>(null);
  const [carregando, setCarregando] = useState(true);
  const pathname = usePathname();
  const router = useRouter();
  const publica = rotasPublicas.some((rota) => pathname === rota || pathname === `${rota}/`);

  useEffect(() => {
    let ativo = true;
    const token = obterTokenLocal();
    if (!token) { setCarregando(false); return; }
    consultarConta()
      .then((conta) => { if (ativo && token === obterTokenLocal()) setUsuario(conta); })
      .catch(() => { if (ativo && token === obterTokenLocal()) setUsuario(null); })
      .finally(() => { if (ativo) setCarregando(false); });
    return () => { ativo = false; };
  }, []);

  useEffect(() => {
    function expirou() { setUsuario(null); }
    window.addEventListener("razao:auth-expired", expirou);
    return () => window.removeEventListener("razao:auth-expired", expirou);
  }, []);

  useEffect(() => {
    if (carregando) return;
    if (!usuario && !publica) router.replace("/login/");
    if (usuario && publica) router.replace("/");
  }, [usuario, carregando, publica, router]);

  const entrar = useCallback(async (email: string, senha: string) => {
    const resultado = await entrarConta({ email, senha });
    // Salva so em sessionStorage; o token nao e colocado em URL ou NEXT_PUBLIC_.
    guardarTokenLocal(resultado.token);
    setUsuario(resultado.usuario);
    router.replace("/");
  }, [router]);

  const sair = useCallback(async () => {
    const revogacao = sairConta(); // Captura o token antes da limpeza local.
    apagarTokenLocal();
    setUsuario(null);
    router.replace("/login/");
    try { await revogacao; } catch { /* revogacao local mesmo sem rede */ }
  }, [router]);

  const atualizarConta = useCallback(async () => {
    const token = obterTokenLocal();
    const conta = await consultarConta();
    if (token && token === obterTokenLocal()) setUsuario(conta);
  }, []);

  return (
    <AuthContext.Provider value={{ usuario, carregando, entrar, sair, atualizarConta }}>
      {carregando || (!usuario && !publica) || (usuario && publica) ? (
        <div className="mx-auto max-w-xl px-6 py-24 text-center text-ink-muted" role="status">
          {carregando ? "Verificando sessão…" : "Redirecionando…"}
        </div>
      ) : <Fragment key={usuario?.id ?? "publico"}>{children}</Fragment>}
    </AuthContext.Provider>
  );
}
