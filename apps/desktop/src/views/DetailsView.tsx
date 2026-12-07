import React, { useState, useEffect, useRef, useCallback } from "react";
import {
  MediaDetailsView,
  MediaDetailsSkeleton,
  type MediaDetailsViewProps,
} from "@repo/ui/media-details-view";
import type { SharedMediaSliderItem } from "@repo/ui/media-slider";
import { MediaItem, MediaDetails, WatchlistItem } from "../types";
import {
  fetchMediaDetails,
  fetchTvSeasonEpisodes,
  fetchTvSeriesRatings,
  fetchWatchProviders,
  fetchMediaLogo,
} from "../lib/api";
import MediaRail from "../components/MediaRail";

interface DetailsViewProps {
  media: MediaItem;
  onBack?: () => void;
  onWatch?: (item: MediaItem, season?: number, episode?: number) => void;
  onSelectMedia: (item: MediaItem) => void;
  watchlist: WatchlistItem[];
  onToggleWatchlist: (item: MediaItem) => void;
}

export default function DetailsView({
  media,
  onBack,
  onWatch,
  onSelectMedia,
  watchlist = [],
  onToggleWatchlist,
}: DetailsViewProps): React.ReactElement {
  const [details, setDetails] = useState<MediaDetails | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const scrollContainerRef = useRef<HTMLDivElement>(null);

  const isWatchlisted = watchlist.some(
    (w) => String(w.mediaId) === String(media.id)
  );

  // Scroll to top when media changes
  useEffect(() => {
    scrollContainerRef.current?.scrollTo({ top: 0 });
  }, [media.id, media.mediaType]);

  // Fetch full details
  useEffect(() => {
    let active = true;
    setIsLoading(true);
    setError(null);

    fetchMediaDetails(media.id, media.mediaType || "movie")
      .then((data) => {
        if (!active) return;
        if (data) {
          setDetails(data);
        } else {
          setError("Failed to load media details");
        }
      })
      .catch((err) => {
        if (!active) return;
        console.error("Failed to load details:", err);
        setError("Failed to load media details");
      })
      .finally(() => {
        if (active) setIsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [media.id, media.mediaType]);

  const handleShare = useCallback(() => {
    if (navigator.clipboard) {
      navigator.clipboard.writeText(
        `Watch ${details?.title || media.title} on Kino+`
      );
    }
  }, [details?.title, media.title]);

  const handleOpenExternalLink = useCallback((url: string) => {
    if (window.ipcRenderer?.openExternal) {
      window.ipcRenderer.openExternal(url);
    } else {
      window.open(url, "_blank", "noopener,noreferrer");
    }
  }, []);

  const handleSelectSliderMedia = useCallback(
    (item: SharedMediaSliderItem) => {
      onSelectMedia(item as unknown as MediaItem);
    },
    [onSelectMedia]
  );

  const handleToggleSliderWatchlist = useCallback(
    (item: SharedMediaSliderItem) => {
      onToggleWatchlist(item as unknown as MediaItem);
    },
    [onToggleWatchlist]
  );

  const handleFetchLogo = useCallback(
    (id: string | number, mediaType?: string) =>
      fetchMediaLogo(id, mediaType === "tv" ? "tv" : "movie"),
    []
  );

  const renderMediaSlider = useCallback(
    ({ title, items }: { title: string; items: SharedMediaSliderItem[] }) => (
      <MediaRail
        title={title}
        items={items as unknown as MediaItem[]}
        onSelectMedia={onSelectMedia}
        onPlayMedia={(item) => onSelectMedia(item)}
        watchlist={watchlist}
        onToggleWatchlist={onToggleWatchlist}
      />
    ),
    [onSelectMedia, watchlist, onToggleWatchlist]
  );

  const SkeletonComponent =
    MediaDetailsSkeleton as unknown as React.ComponentType;
  const DetailsComponent =
    MediaDetailsView as unknown as React.ComponentType<MediaDetailsViewProps>;

  if (isLoading) {
    return (
      <div className="w-full h-full bg-[#0e1013] text-white flex flex-col font-sans select-none overflow-y-auto">
        <SkeletonComponent />
      </div>
    );
  }

  if (error || !details) {
    return (
      <div className="w-full h-full bg-[#0e1013] text-white flex flex-col items-center justify-center font-sans p-6 text-center select-none">
        <div className="w-16 h-16 rounded-full bg-red-950/60 border border-[#f2545b]/30 flex items-center justify-center text-[#f2545b] mb-4">
          <svg
            className="w-8 h-8"
            fill="none"
            stroke="currentColor"
            viewBox="0 0 24 24"
          >
            <path
              strokeLinecap="round"
              strokeLinejoin="round"
              strokeWidth="2"
              d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"
            />
          </svg>
        </div>
        <h2 className="text-xl font-bold text-white mb-2">
          Internal Server Error
        </h2>
        <p className="text-sm text-zinc-400 max-w-md mb-6">
          Unable to load details for this title right now. Please try again.
        </p>
        <div className="flex gap-3">
          {onBack && (
            <button
              type="button"
              onClick={onBack}
              className="px-5 py-2 bg-zinc-800 hover:bg-zinc-700 text-white rounded-lg text-sm font-semibold transition-colors cursor-pointer"
            >
              Go Back
            </button>
          )}
          <button
            type="button"
            onClick={() => window.location.reload()}
            className="px-5 py-2 bg-[#f2545b] hover:bg-[#e0434b] text-white rounded-lg text-sm font-semibold transition-colors cursor-pointer shadow-lg shadow-[#f2545b]/25"
          >
            Retry
          </button>
        </div>
      </div>
    );
  }

  const resolvedMediaType = (details.mediaType ||
    media.mediaType ||
    "movie") as "movie" | "tv";

  return (
    <div
      ref={scrollContainerRef}
      className="h-full w-full bg-[#0e1013] text-white flex flex-col font-sans select-none overflow-x-clip overflow-y-auto"
    >
      <DetailsComponent
        mediaId={media.id}
        mediaType={resolvedMediaType}
        details={details}
        isWatchlisted={isWatchlisted}
        onToggleWatchlist={() => onToggleWatchlist(media)}
        onShare={handleShare}
        fetchTvSeasonEpisodes={
          resolvedMediaType === "tv" ? fetchTvSeasonEpisodes : undefined
        }
        fetchTvSeriesRatings={
          resolvedMediaType === "tv" ? fetchTvSeriesRatings : undefined
        }
        fetchWatchProviders={fetchWatchProviders}
        onSelectMedia={handleSelectSliderMedia}
        onSelectEpisode={
          onWatch
            ? (season: number, episode: number) =>
                onWatch(media, season, episode)
            : undefined
        }
        watchlist={watchlist}
        onToggleSliderWatchlist={handleToggleSliderWatchlist}
        fetchLogo={handleFetchLogo}
        renderMediaSlider={renderMediaSlider}
        onOpenExternalLink={handleOpenExternalLink}
        trailerEmbedBaseUrl="https://www.youtube-nocookie.com/embed"
      />
    </div>
  );
}
