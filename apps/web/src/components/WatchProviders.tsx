"use client";

import React, { useCallback } from "react";
import Image from "next/image";
import {
  WatchProviders as SharedWatchProviders,
  type RenderProviderLogo,
} from "@repo/ui/watch-providers";
import { getWatchProviders } from "../lib/tmdb";

interface WatchProvidersProps {
  mediaId: string | number;
  mediaType: "movie" | "tv";
  variant?: "full" | "compact";
}

export default function WatchProviders({
  mediaId,
  mediaType,
  variant = "full",
}: WatchProvidersProps) {
  const renderLogo = useCallback<RenderProviderLogo>(
    (src, alt) => (
      <Image
        src={src}
        alt={alt}
        fill
        sizes="40px"
        className="object-cover transition-transform duration-200 group-hover:scale-105"
      />
    ),
    []
  );

  return (
    <SharedWatchProviders
      mediaId={mediaId}
      mediaType={mediaType}
      variant={variant}
      fetchWatchProviders={getWatchProviders}
      renderLogo={renderLogo}
    />
  );
}
