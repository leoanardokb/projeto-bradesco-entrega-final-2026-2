"use client";

import { usePathname } from "next/navigation";
import { HelpBubble } from "@/components/HelpBubble";
import { NoticeBar } from "@/components/NoticeBar";
import { useAuth } from "@/components/AuthProvider";

export function ProtectedExtras() {
  const pathname = usePathname();
  const { usuario } = useAuth();
  if (!usuario || ["/login", "/login/", "/cadastro", "/cadastro/"].includes(pathname)) return null;
  return <><HelpBubble /><NoticeBar /></>;
}
