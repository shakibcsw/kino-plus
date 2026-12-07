import React, { useCallback } from "react";
import { WatchProviders as SharedWatchProviders } from "@repo/ui/watch-providers";
import { fetchWatchProviders } from "../lib/api";

interface WatchProvidersProps {
  mediaId: string | number;
  mediaType: "movie" | "tv";
  variant?: "full" | "compact";
}

export default function WatchProviders({
  mediaId,
  mediaType,
  variant = "full",
}: WatchProvidersProps): React.ReactElement {
  const handleOpenLink = useCallback((url: string) => {
    if (window.ipcRenderer?.openExternal) {
      window.ipcRenderer.openExternal(url);
    } else {
      window.open(url, "_blank", "noopener,noreferrer");
    }
  }, []);

  const ProvidersComponent = SharedWatchProviders as unknown as React.ComponentType<{
    mediaId: string | number;
    mediaType: "movie" | "tv";
    variant?: "full" | "compact";
    fetchWatchProviders: typeof fetchWatchProviders;
    onOpenLink: (url: string) => void;
  }>;

  return (
    <ProvidersComponent
      mediaId={mediaId}
      mediaType={mediaType}
      variant={variant}
      fetchWatchProviders={fetchWatchProviders}
      onOpenLink={handleOpenLink}
    />
  );
}
