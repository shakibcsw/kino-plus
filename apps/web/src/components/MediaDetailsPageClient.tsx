"use client";

import React, { useState, useEffect, useCallback } from "react";
import Image from "next/image";
import Link from "next/link";
import Footer from "./Footer";
import AuthModal from "./AuthModal";
import MediaSlider from "./MediaSlider";
import Header from "./Header";
import KinoLogo from "./KinoLogo";
import {
  MediaDetailsView,
  MediaDetailsSkeleton,
  type RenderDetailsImage,
  type SharedMediaDetails,
} from "@repo/ui/media-details-view";
import type { SharedMediaSliderItem } from "@repo/ui/media-slider";
import {
  getMediaDetails,
  getTvSeasonEpisodes,
  getTvSeriesRatings,
  getWatchProviders,
  MediaDetails,
  TrendingMovie,
} from "../lib/tmdb";
import { useUserData } from "../context/UserDataContext";

interface MediaDetailsPageClientProps {
  mediaId: string;
  mediaType: "movie" | "tv";
}

const renderNextDetailsImage: RenderDetailsImage = ({
  src,
  alt,
  className = "",
  fill,
  priority,
  sizes,
  width,
  height,
  unoptimized,
}) => (
  <Image
    src={src}
    alt={alt}
    fill={fill}
    width={!fill ? width : undefined}
    height={!fill ? height : undefined}
    priority={priority}
    sizes={sizes}
    unoptimized={unoptimized ?? src.startsWith("http")}
    className={className}
  />
);

export default function MediaDetailsPageClient({
  mediaId,
  mediaType,
}: MediaDetailsPageClientProps) {
  const { isInWatchlist, toggleWatchlist } = useUserData();
  const isWatchlisted = isInWatchlist(mediaType, mediaId);

  const [details, setDetails] = useState<MediaDetails | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [isAuthModalOpen, setIsAuthModalOpen] = useState<boolean>(false);

  const handleToggleWatchlist = async () => {
    if (!details) return;
    await toggleWatchlist({
      mediaId,
      mediaType,
      title: details.title,
      posterPath: details.poster,
      backdropPath: details.backdrop,
      logoPath: details.logo,
      logo: details.logo,
      overview: details.overview,
      rating: details.rating,
      voteAverage: details.rating,
      category: details.genres ? details.genres.join(", ") : undefined,
      genres: details.genres,
    });
  };

  useEffect(() => {
    let isMounted = true;
    async function loadData() {
      setIsLoading(true);
      setError(null);
      try {
        const data = await getMediaDetails(mediaId, mediaType);
        if (isMounted) {
          setDetails(data);
        }
      } catch (err: unknown) {
        console.error(`Failed to load ${mediaType} details:`, err);
        if (isMounted) {
          setError("Internal Server Error");
        }
      } finally {
        if (isMounted) {
          setIsLoading(false);
        }
      }
    }

    if (mediaId) {
      loadData();
    }
    return () => {
      isMounted = false;
    };
  }, [mediaId, mediaType]);

  const renderMediaSlider = useCallback(
    ({ title, items }: { title: string; items: SharedMediaSliderItem[] }) => (
      <MediaSlider title={title} items={items as TrendingMovie[]} />
    ),
    []
  );

  if (isLoading) {
    return (
      <div className="min-h-screen w-full bg-[#0e1013] text-white flex flex-col font-sans">
        <div className="h-14 border-b border-[#2b2d32] bg-[#18191c]/80 animate-pulse" />
        <MediaDetailsSkeleton />
      </div>
    );
  }

  if (error || !details) {
    return (
      <div className="min-h-screen w-full bg-[#0e1013] text-white flex flex-col font-sans">
        <header className="fixed top-0 left-0 right-0 z-50 w-full bg-[#18191c]/95 backdrop-blur-md border-b border-[#2b2d32] px-4 sm:px-6 lg:px-8 py-2.5 flex items-center justify-between">
          <KinoLogo href="/" size="md" />
        </header>

        <div className="flex-1 flex flex-col items-center justify-center pt-24 pb-16 px-4 text-center">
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
            Unable to load the requested{" "}
            {mediaType === "tv" ? "show" : "movie"} details right now. Please
            try again or explore other titles.
          </p>
          <div className="flex gap-3">
            <button
              type="button"
              onClick={() => window.location.reload()}
              className="px-5 py-2 bg-[#f2545b] hover:bg-[#e0434b] text-white rounded-lg text-sm font-semibold transition-colors cursor-pointer shadow-lg shadow-[#f2545b]/25"
            >
              Retry
            </button>
            <Link
              href="/"
              className="px-5 py-2 bg-zinc-800 hover:bg-zinc-700 text-white rounded-lg text-sm font-semibold transition-colors"
            >
              Back to Home
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen w-full bg-[#0e1013] text-white flex flex-col font-sans select-none pt-[57px] overflow-x-clip">
      <Header onOpenAuth={() => setIsAuthModalOpen(true)} />

      <MediaDetailsView
        mediaId={mediaId}
        mediaType={mediaType}
        details={details as unknown as SharedMediaDetails}
        isWatchlisted={isWatchlisted}
        onToggleWatchlist={handleToggleWatchlist}
        fetchTvSeasonEpisodes={
          mediaType === "tv" ? getTvSeasonEpisodes : undefined
        }
        fetchTvSeriesRatings={
          mediaType === "tv" ? getTvSeriesRatings : undefined
        }
        fetchWatchProviders={getWatchProviders}
        renderImage={renderNextDetailsImage}
        renderMediaSlider={renderMediaSlider}
      />

      {/* Get Kino on Your Devices CTA */}
      <section className="w-full px-4 sm:px-6 lg:px-8 py-12 sm:py-16 text-center">
        <h2 className="text-xl sm:text-2xl font-bold text-white mb-2">
          Get Kino on Your Devices
        </h2>
        <p className="text-xs sm:text-sm text-zinc-400 mb-6 font-medium">
          Free on 20+ platforms. Pick yours.
        </p>

        <div className="flex flex-wrap items-center justify-center gap-3 sm:gap-4 mb-5">
          <div className="flex items-center gap-3 px-5 py-3 rounded-xl bg-[#18191c] hover:bg-[#202227] transition-all cursor-pointer text-left shadow-lg">
            <svg className="w-6 h-6 fill-white" viewBox="0 0 24 24">
              <path d="M18.71 19.5c-.83 1.24-1.71 2.45-3.05 2.47-1.34.03-1.77-.79-3.29-.79-1.53 0-2 .77-3.27.82-1.31.05-2.3-1.32-3.14-2.53C4.25 17 2.94 12.45 4.7 9.39c.87-1.52 2.43-2.48 4.12-2.51 1.28-.02 2.5.87 3.29.87.78 0 2.26-1.07 3.81-.91.65.03 2.47.26 3.64 1.98-.09.06-2.17 1.28-2.15 3.81.03 3.02 2.65 4.03 2.68 4.04-.03.07-.42 1.44-1.38 2.83M15.97 6.38c.62-.75 1.04-1.8 0.93-2.85-.9.04-1.99.6-2.61 1.34-.55.63-1.03 1.66-.9 2.69.99.08 2.01-.5 2.58-1.18z" />
            </svg>
            <div>
              <p className="text-xs font-bold text-white">App Store</p>
              <p className="text-[10px] text-zinc-400">iOS &amp; Apple TV</p>
            </div>
          </div>

          <div className="flex items-center gap-3 px-5 py-3 rounded-xl bg-[#18191c] hover:bg-[#202227] transition-all cursor-pointer text-left shadow-lg">
            <svg className="w-6 h-6" viewBox="0 0 24 24">
              <path
                fill="#4285F4"
                d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17Z"
              />
              <path
                fill="#34A853"
                d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.05c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.1-6.72-4.93H1.25v3.15C3.26 21.36 7.33 24 12 24Z"
              />
              <path
                fill="#FBBC05"
                d="M5.28 14.27c-.25-.72-.38-1.49-.38-2.27s.13-1.55.38-2.27V6.58H1.25C.45 8.18 0 10.03 0 12s.45 3.82 1.25 5.42l4.03-3.15Z"
              />
              <path
                fill="#EA4335"
                d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.33 0 3.26 2.64 1.25 6.58l4.03 3.15c.95-2.83 3.6-4.98 6.72-4.98Z"
              />
            </svg>
            <div>
              <p className="text-xs font-bold text-white">Google Play</p>
              <p className="text-[10px] text-zinc-400">Android</p>
            </div>
          </div>

          <div className="flex items-center gap-3 px-5 py-3 rounded-xl bg-[#18191c] hover:bg-[#202227] transition-all cursor-pointer text-left shadow-lg">
            <svg
              className="w-6 h-6 fill-none stroke-current text-white"
              strokeWidth="2"
              viewBox="0 0 24 24"
            >
              <rect x="2" y="7" width="20" height="15" rx="2" ry="2" />
              <polyline points="17 2 12 7 7 2" />
            </svg>
            <div>
              <p className="text-xs font-bold text-white">TV</p>
              <p className="text-[10px] text-zinc-400">Fire TV, Roku &amp; more</p>
            </div>
          </div>
        </div>

        <Link
          href="/"
          className="text-xs sm:text-sm font-semibold text-[#f2545b] hover:text-[#ff757b] transition-colors inline-flex items-center gap-1"
        >
          <span>See all supported devices</span>
          <span>→</span>
        </Link>
      </section>

      <Footer />

      <AuthModal
        isOpen={isAuthModalOpen}
        onClose={() => setIsAuthModalOpen(false)}
      />
    </div>
  );
}
