import React from "react";
import Link from "next/link";
import { KinoLogo as SharedKinoLogo } from "@repo/ui/kino-logo";

interface KinoLogoProps {
  className?: string;
  size?: "sm" | "md" | "lg" | "xl";
  href?: string;
  renderLink?: (content: React.ReactNode) => React.ReactNode;
}

export default function KinoLogo({ href, ...props }: KinoLogoProps): React.ReactElement {
  const Logo = SharedKinoLogo as React.ComponentType<KinoLogoProps>;
  if (href) {
    return (
      <Logo
        {...props}
        renderLink={(content: React.ReactNode) => (
          <Link href={href} className="inline-flex items-center flex-shrink-0 group">
            {content}
          </Link>
        )}
      />
    );
  }
  return <Logo {...props} />;
}
