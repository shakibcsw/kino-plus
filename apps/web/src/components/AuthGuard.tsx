"use client";

import React, { useEffect, useState } from "react";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "../context/AuthContext";
import { getClientAccessToken } from "../lib/auth.client";

const PUBLIC_PATHS = ["/", "/auth/callback"];

export default function AuthGuard({
  children,
}: {
  children: React.ReactNode;
}): React.ReactElement {
  const pathname = usePathname();
  const router = useRouter();
  const { isAuthenticated, isLoading, token } = useAuth();
  const [isMounted, setIsMounted] = useState(false);

  useEffect(() => {
    setIsMounted(true);
  }, []);

  const isPublic =
    PUBLIC_PATHS.includes(pathname) || pathname.startsWith("/auth/callback");

  const hasToken = Boolean(token || getClientAccessToken());

  useEffect(() => {
    if (!isMounted || isLoading || isPublic) return;

    if (!isAuthenticated && !hasToken) {
      router.replace("/");
    }
  }, [isMounted, isLoading, isPublic, isAuthenticated, hasToken, router]);

  // Public routes (landing page, oauth callback) render without hindrance
  if (isPublic) {
    return <>{children}</>;
  }

  // Prevent flash of protected content while authentication state is resolving
  if (!isMounted || isLoading || (!isAuthenticated && !hasToken)) {
    return (
      <div className="min-h-screen w-full bg-[#0e1013] flex items-center justify-center">
        <div className="w-8 h-8 border-2 border-[#f2545b] border-t-transparent rounded-full animate-spin" />
      </div>
    );
  }

  return <>{children}</>;
}
