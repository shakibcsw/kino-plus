import React from "react";
import { MediaItem, WatchlistItem } from "../types";
import { MediaSlider as SharedMediaSlider } from "@repo/ui/media-slider";
import { fetchMediaLogo } from "../lib/api";
import { type RenderMediaImage } from "@repo/ui/media-card";

type SharedMediaRailProps = {
  title: string;
  items: MediaItem[];
  isLoading?: boolean;
  onSelectMedia: (item: MediaItem) => void;
  onPlayMedia?: (item: MediaItem) => void;
  watchlist?: WatchlistItem[];
  onToggleWatchlist?: (item: MediaItem) => void;
  renderImage: RenderMediaImage;
  fetchLogo: typeof fetchMediaLogo;
};

interface MediaRailProps {
  title: string;
  items: MediaItem[];
  isLoading?: boolean;
  onSelectMedia: (item: MediaItem) => void;
  onPlayMedia?: (item: MediaItem) => void;
  watchlist?: WatchlistItem[];
  onToggleWatchlist?: (item: MediaItem) => void;
}

const renderPlainImage: RenderMediaImage = (src, alt, fill) => (
  <img
    src={src}
    alt={alt}
    className={`object-cover object-center ${fill ? "w-full h-full" : ""}`}
    loading="lazy"
  />
);

export default function MediaRail(props: MediaRailProps): React.ReactElement {
  const SliderComponent = SharedMediaSlider as unknown as React.ComponentType<SharedMediaRailProps>;
  return (
    <SliderComponent
      {...props}
      renderImage={renderPlainImage}
      fetchLogo={fetchMediaLogo}
    />
  );
}

