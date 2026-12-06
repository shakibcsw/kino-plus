import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

const AUTH_STORAGE_KEY = "kino_plus_auth_token";
const REFRESH_STORAGE_KEY = "kino_plus_refresh_token";

const PUBLIC_PREFIXES = [
  "/auth/callback",
  "/_next",
  "/favicon",
  "/api",
];

export function proxy(request: NextRequest) {
  const { pathname, searchParams } = request.nextUrl;

  // 1. Root landing page is public
  if (pathname === "/") {
    return NextResponse.next();
  }

  // 2. Public paths and static assets (images, icons, fonts, site.webmanifest, etc.)
  if (
    PUBLIC_PREFIXES.some((prefix) => pathname.startsWith(prefix)) ||
    pathname.includes(".")
  ) {
    return NextResponse.next();
  }

  // 3. Check for auth tokens in cookies or query params (e.g. OAuth redirects)
  const authToken =
    request.cookies.get(AUTH_STORAGE_KEY)?.value ||
    request.cookies.get(REFRESH_STORAGE_KEY)?.value ||
    searchParams.get("token") ||
    searchParams.get("refreshToken");

  const isAuthenticated = Boolean(authToken && authToken.trim().length > 0);

  // 4. If not authenticated, redirect to the landing page
  if (!isAuthenticated) {
    const redirectUrl = new URL("/", request.url);
    return NextResponse.redirect(redirectUrl);
  }

  return NextResponse.next();
}

export default proxy;

export const config = {
  matcher: [
    /*
     * Match all request paths except static resources:
     * - _next/static (static files)
     * - _next/image (image optimization files)
     * - favicon.ico (favicon file)
     */
    "/((?!_next/static|_next/image|favicon.ico).*)",
  ],
};
