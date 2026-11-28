"use client";
import { useEffect, useState } from "react";
export function ThemeToggle() {
  const [claro,setClaro]=useState(false);
  useEffect(()=>{setClaro(document.documentElement.dataset.theme==="light");},[]);
  function alternar(){const novo=!claro;setClaro(novo);document.documentElement.dataset.theme=novo?"light":"dark";try{localStorage.setItem("bradesco.theme",novo?"light":"dark");}catch{}}
  return <button type="button" onClick={alternar} aria-label={claro?"Ativar tema escuro":"Ativar tema claro"} aria-pressed={claro}
    className="flex shrink-0 items-center gap-2 rounded-full border border-hairline bg-surface px-3 py-2 text-xs font-medium text-ink hover:border-accent">
    <span aria-hidden="true">{claro?"☾":"☀"}</span><span className="hidden sm:inline">{claro?"Escuro":"Claro"}</span>
  </button>;
}
export function BrandLogo(){return <span role="img" aria-label="Bradesco" className="inline-block h-9 w-[161px] shrink-0">
  <img className="theme-logo-dark" src="/bradesco-logo-branco.svg" width={161} height={36} alt=""/>
  <img className="theme-logo-light" src="/bradesco-logo.svg" width={161} height={36} alt=""/>
</span>;}
