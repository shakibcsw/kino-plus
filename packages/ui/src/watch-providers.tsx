import React, { useState, useEffect, type ReactNode } from "react";

export interface SharedWatchProviderItem {
  id: number;
  name: string;
  logo: string | null;
  category: "stream" | "rent" | "buy";
  countries: string[];
  regionLabel: string;
}

export interface SharedWatchProvidersResponse {
  link: string;
  streaming: SharedWatchProviderItem[];
  stores: SharedWatchProviderItem[];
}

export type RenderProviderLogo = (src: string, alt: string) => ReactNode;

export interface WatchProvidersProps {
  mediaId: string | number;
  mediaType: "movie" | "tv";
  variant?: "full" | "compact";
  fetchWatchProviders: (
    id: string | number,
    mediaType: "movie" | "tv"
  ) => Promise<SharedWatchProvidersResponse | null>;
  renderLogo?: RenderProviderLogo;
  onOpenLink?: (url: string) => void;
}

const defaultRenderLogo: RenderProviderLogo = (src, alt) => (
  <img
    src={src}
    alt={alt}
    className="w-full h-full object-cover transition-transform duration-200 group-hover:scale-105"
  />
);

export function WatchProviders({
  mediaId,
  mediaType,
  variant = "full",
  fetchWatchProviders,
  renderLogo = defaultRenderLogo,
  onOpenLink,
}: WatchProvidersProps): React.ReactElement {
  const [data, setData] = useState<SharedWatchProvidersResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    let active = true;
    setIsLoading(true);
    fetchWatchProviders(mediaId, mediaType)
      .then((res) => {
        if (!active) return;
        setData(res);
      })
      .finally(() => {
        if (active) setIsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [mediaId, mediaType, fetchWatchProviders]);

  const handleOpenLink = (e?: React.MouseEvent, url?: string) => {
    const target = url || data?.link;
    if (!target) return;
    if (onOpenLink) {
      e?.preventDefault();
      onOpenLink(target);
    }
  };

  if (isLoading) {
    return (
      <div className="w-full space-y-4 py-1 animate-pulse">
        <div className="flex items-center gap-2">
          <div className="w-20 h-4 rounded bg-zinc-800/80" />
          <div className="w-8 h-4 rounded bg-zinc-800/60" />
        </div>
        <div className="flex flex-wrap gap-2.5">
          {[0, 1, 2, 3].map((i) => (
            <div
              key={i}
              className="h-14 rounded-xl bg-[#14151a] min-w-[145px] sm:min-w-[175px] max-w-[240px] flex-1 sm:flex-none"
            />
          ))}
        </div>
      </div>
    );
  }

  const streaming = data?.streaming || [];
  const stores = data?.stores || [];
  const hasAny = streaming.length > 0 || stores.length > 0;

  if (!hasAny) {
    return (
      <div className="py-3 px-4 rounded-xl bg-white/[0.02] text-zinc-400 text-xs flex items-center gap-2.5">
        <svg
          className="w-4 h-4 text-zinc-500 shrink-0"
          fill="none"
          stroke="currentColor"
          viewBox="0 0 24 24"
        >
          <path
            strokeLinecap="round"
            strokeLinejoin="round"
            strokeWidth="2"
            d="M13 16h-1v-4h-1m1-4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
          />
        </svg>
        <span>
          No official streaming or digital purchase options currently listed for
          this title.
        </span>
      </div>
    );
  }

  const renderBadge = (item: SharedWatchProviderItem) => {
    const categoryLabel =
      item.category === "stream"
        ? "Stream"
        : item.category === "rent"
        ? "Rent"
        : "Buy";

    return (
      <a
        key={`${item.id}-${item.category}`}
        href={data?.link || "#"}
        target="_blank"
        rel="noopener noreferrer"
        onClick={(e) => handleOpenLink(e, data?.link)}
        className="group relative flex items-center gap-3 p-2 sm:p-2.5 rounded-xl bg-[#14151a] hover:bg-[#1b1c24] transition-all duration-200 hover:-translate-y-0.5 hover:shadow-lg hover:shadow-black/50 cursor-pointer overflow-hidden min-w-[145px] sm:min-w-[175px] max-w-[240px] flex-1 sm:flex-none"
        title={`Watch on ${item.name} (${categoryLabel})`}
      >
        <div className="relative w-9 h-9 sm:w-10 sm:h-10 rounded-lg sm:rounded-xl overflow-hidden bg-black/60 shrink-0 shadow-sm">
          {item.logo ? (
            renderLogo(item.logo, item.name)
          ) : (
            <div className="w-full h-full flex items-center justify-center text-[10px] sm:text-xs text-zinc-300 font-bold bg-zinc-800">
              {item.name.slice(0, 2).toUpperCase()}
            </div>
          )}
        </div>

        <div className="min-w-0 flex-1 pr-1">
          <p className="text-xs sm:text-[13px] font-semibold text-zinc-200 group-hover:text-white transition-colors truncate">
            {item.name}
          </p>
          <p className="text-[10px] sm:text-[11px] text-zinc-500 group-hover:text-zinc-400 transition-colors truncate flex items-center gap-1.5 mt-0.5">
            <span className="font-medium text-zinc-400">{categoryLabel}</span>
            {item.regionLabel && (
              <>
                <span className="text-zinc-600">·</span>
                <span className="truncate">{item.regionLabel}</span>
              </>
            )}
          </p>
        </div>

        <div className="shrink-0 text-zinc-600 group-hover:text-zinc-300 transition-all duration-200 group-hover:translate-x-0.5 group-hover:-translate-y-0.5">
          <svg
            className="w-3.5 h-3.5"
            fill="none"
            stroke="currentColor"
            viewBox="0 0 24 24"
          >
            <path
              strokeLinecap="round"
              strokeLinejoin="round"
              strokeWidth="2"
              d="M7 17L17 7M17 7H9M17 7V15"
            />
          </svg>
        </div>
      </a>
    );
  };

  return (
    <div className="w-full space-y-6">
      {streaming.length > 0 && (
        <div>
          <div className="flex items-center gap-2 mb-3">
            <span className="w-1.5 h-1.5 rounded-full bg-[#f2545b]" />
            <h4 className="text-xs sm:text-sm font-semibold tracking-wide text-zinc-300">
              Stream
            </h4>
            <span className="text-[10px] font-medium text-zinc-500 bg-white/[0.04] px-1.5 py-0.5 rounded-md border border-white/[0.06]">
              {streaming.length}
            </span>
          </div>

          <div className="flex flex-wrap gap-2.5">
            {streaming.map(renderBadge)}
          </div>
        </div>
      )}

      {stores.length > 0 && variant === "full" && (
        <div>
          <div className="flex items-center gap-2 mb-3">
            <span className="w-1.5 h-1.5 rounded-full bg-zinc-500" />
            <h4 className="text-xs sm:text-sm font-semibold tracking-wide text-zinc-300">
              Rent or Buy
            </h4>
            <span className="text-[10px] font-medium text-zinc-500 bg-white/[0.04] px-1.5 py-0.5 rounded-md border border-white/[0.06]">
              {stores.length}
            </span>
          </div>

          <div className="flex flex-wrap gap-2.5">
            {stores.slice(0, 10).map(renderBadge)}
          </div>
        </div>
      )}

      {data?.link && (
        <div className="pt-2 flex flex-wrap items-center justify-between gap-2 text-[11px] text-zinc-500 border-t border-white/[0.04]">
          <span className="flex items-center gap-1.5">
            <svg
              className="w-3.5 h-3.5 text-zinc-600"
              fill="none"
              stroke="currentColor"
              viewBox="0 0 24 24"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth="2"
                d="M13 16h-1v-4h-1m1-4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
              />
            </svg>
            Streaming options powered by JustWatch
          </span>
          <a
            href={data.link}
            target="_blank"
            rel="noopener noreferrer"
            onClick={(e) => handleOpenLink(e, data.link)}
            className="text-zinc-400 hover:text-white inline-flex items-center gap-1 transition-colors hover:underline"
          >
            <span>View all regions &amp; pricing</span>
            <svg
              className="w-3 h-3"
              fill="none"
              stroke="currentColor"
              viewBox="0 0 24 24"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth="2"
                d="M10 6H6a2 2 0 00-2 2v10a2 2 0 002 2h10a2 2 0 002-2v-4M14 4h6m0 0v6m0-6L10 14"
              />
            </svg>
          </a>
        </div>
      )}
    </div>
  );
}
