import React, {
  useState,
  useEffect,
  useRef,
  useCallback,
  type ReactNode,
} from "react";
import { SeasonTabsList, type SharedFormattedSeason } from "./season-tabs-list";
import {
  SeriesRatingsGraph,
  type SharedSeriesRatingsGraphData,
} from "./series-ratings-graph";
import {
  WatchProviders,
  type SharedWatchProvidersResponse,
} from "./watch-providers";
import { MediaSlider, type SharedMediaSliderItem } from "./media-slider";
import type { RenderMediaImage } from "./media-card";

export interface SharedCastMember {
  id: number;
  name: string;
  character: string;
  profileUrl: string | null;
}

export interface SharedExtraVideo {
  id: string;
  key: string;
  name: string;
  site?: string;
  type?: string;
  thumbnail: string;
}

export interface SharedFormattedEpisode {
  id: number;
  episodeNumber: number;
  seasonNumber: number;
  name: string;
  overview: string;
  still: string | null;
  runtime: number;
  airDate: string;
  rating: number;
}

export interface SharedMediaDetails {
  id: number | string;
  title: string;
  tagline?: string;
  overview: string;
  poster: string | null;
  backdrop: string | null;
  rating: number;
  voteCount?: number;
  numberOfSeasons?: number;
  numberOfEpisodes?: number;
  certification?: string;
  releaseDate: string;
  releaseYear?: string;
  runtime?: string;
  genres: string[];
  director?: string;
  cast: SharedCastMember[];
  trailers?: SharedExtraVideo[];
  recommendations: SharedMediaSliderItem[];
  castWorks?: SharedMediaSliderItem[];
  studioWorks?: SharedMediaSliderItem[];
  studioName?: string;
  mediaType: "movie" | "tv";
  logo?: string | null;
  seasons?: SharedFormattedSeason[];
}

export interface DetailsImageProps {
  src: string;
  alt: string;
  className?: string;
  fill?: boolean;
  priority?: boolean;
  sizes?: string;
  width?: number;
  height?: number;
  unoptimized?: boolean;
}

export type RenderDetailsImage = (props: DetailsImageProps) => ReactNode;

export interface MediaDetailsViewProps {
  mediaId: string | number;
  mediaType: "movie" | "tv";
  details: SharedMediaDetails;
  isWatchlisted: boolean;
  onToggleWatchlist: () => void;
  onShare?: () => void;
  fetchTvSeasonEpisodes?: (
    id: string | number,
    season: number
  ) => Promise<SharedFormattedEpisode[]>;
  fetchTvSeriesRatings?: (
    id: string | number
  ) => Promise<SharedSeriesRatingsGraphData | null>;
  fetchWatchProviders: (
    id: string | number,
    type: "movie" | "tv"
  ) => Promise<SharedWatchProvidersResponse | null>;
  onSelectMedia?: (item: SharedMediaSliderItem) => void;
  onSelectEpisode?: (season: number, episode: number) => void;
  watchlist?: any[];
  onToggleSliderWatchlist?: (item: SharedMediaSliderItem) => void;
  fetchLogo?: (
    id: string | number,
    mediaType?: string
  ) => Promise<string | null>;
  renderImage?: RenderDetailsImage;
  renderSliderImage?: RenderMediaImage;
  renderMediaSlider?: (props: {
    title: string;
    items: SharedMediaSliderItem[];
  }) => ReactNode;
  onOpenExternalLink?: (url: string) => void;
  trailerEmbedBaseUrl?: string;
}

const defaultRenderImage: RenderDetailsImage = ({
  src,
  alt,
  className = "",
  fill,
  priority,
}) => (
  <img
    src={src}
    alt={alt}
    loading={priority ? "eager" : "lazy"}
    className={`${fill ? "w-full h-full" : ""} ${className}`.trim()}
  />
);

export function MediaDetailsSkeleton(): React.ReactElement {
  return (
    <div className="flex-1 w-full px-4 sm:px-6 lg:px-8 pt-10 space-y-8 animate-pulse">
      <div className="h-[400px] w-full bg-zinc-800/40 rounded-2xl" />
      <div className="h-10 w-64 bg-zinc-800/60 rounded" />
      <div className="h-24 w-full bg-zinc-800/30 rounded-xl" />
    </div>
  );
}

export function MediaDetailsView({
  mediaId,
  mediaType,
  details,
  isWatchlisted,
  onToggleWatchlist,
  onShare,
  fetchTvSeasonEpisodes,
  fetchTvSeriesRatings,
  fetchWatchProviders,
  onSelectMedia,
  onSelectEpisode,
  watchlist = [],
  onToggleSliderWatchlist,
  fetchLogo,
  renderImage = defaultRenderImage,
  renderSliderImage,
  renderMediaSlider,
  onOpenExternalLink,
  trailerEmbedBaseUrl = "https://www.youtube.com/embed",
}: MediaDetailsViewProps): React.ReactElement {
  const isTv = (details.mediaType || mediaType) === "tv";
  const releaseYear =
    details.releaseYear ||
    (details.releaseDate ? details.releaseDate.slice(0, 4) : "");
  const seasonCount =
    details.numberOfSeasons ||
    details.seasons?.filter((s) => s.seasonNumber > 0).length ||
    1;

  // TV Season & Episode browsing states
  const [selectedSeason, setSelectedSeason] = useState<number>(1);
  const [seasonEpisodes, setSeasonEpisodes] = useState<
    SharedFormattedEpisode[]
  >([]);
  const [isEpisodesLoading, setIsEpisodesLoading] = useState<boolean>(false);
  const [activeTab, setActiveTab] = useState<"episodes" | "graph" | "watch">(
    "episodes"
  );
  const [graphData, setGraphData] =
    useState<SharedSeriesRatingsGraphData | null>(null);
  const [isGraphLoading, setIsGraphLoading] = useState<boolean>(false);

  const [activeTrailer, setActiveTrailer] = useState<SharedExtraVideo | null>(
    null
  );
  const [copiedToast, setCopiedToast] = useState<boolean>(false);

  // Reset TV tab & graph cache when switching to a different title
  useEffect(() => {
    setActiveTab("episodes");
    setGraphData(null);
    setIsGraphLoading(false);
    setActiveTrailer(null);
  }, [mediaId, mediaType]);

  // Close trailer modal on Escape key
  useEffect(() => {
    if (!activeTrailer) return;
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setActiveTrailer(null);
      }
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [activeTrailer]);

  // Synchronize initial season from details
  useEffect(() => {
    if (details.seasons && details.seasons.length > 0) {
      const firstValid = details.seasons.find((s) => s.seasonNumber > 0);
      if (firstValid) {
        setSelectedSeason(firstValid.seasonNumber);
      }
    } else {
      setSelectedSeason(1);
    }
  }, [mediaId, details.seasons]);

  // Load episodes for currently selected season (TV only)
  useEffect(() => {
    if (!isTv || !fetchTvSeasonEpisodes || !mediaId) return;
    let isMounted = true;
    setIsEpisodesLoading(true);
    fetchTvSeasonEpisodes(mediaId, selectedSeason)
      .then((eps) => {
        if (isMounted) {
          setSeasonEpisodes(eps || []);
        }
      })
      .catch((err) => {
        console.error("Failed to load season episodes:", err);
        if (isMounted) {
          setSeasonEpisodes([]);
        }
      })
      .finally(() => {
        if (isMounted) {
          setIsEpisodesLoading(false);
        }
      });
    return () => {
      isMounted = false;
    };
  }, [isTv, mediaId, selectedSeason, fetchTvSeasonEpisodes]);

  // Episodes carousel horizontal scroll ref & helper
  const episodesScrollRef = useRef<HTMLDivElement>(null);
  const [canScrollEpsLeft, setCanScrollEpsLeft] = useState(false);
  const [canScrollEpsRight, setCanScrollEpsRight] = useState(false);

  const checkEpsScroll = useCallback(() => {
    const el = episodesScrollRef.current;
    if (!el) return;
    setCanScrollEpsLeft(el.scrollLeft > 10);
    setCanScrollEpsRight(el.scrollLeft < el.scrollWidth - el.clientWidth - 10);
  }, []);

  const scrollEpisodes = (direction: "left" | "right") => {
    const el = episodesScrollRef.current;
    if (!el) return;
    const scrollAmount = el.clientWidth * 0.75;
    el.scrollBy({
      left: direction === "left" ? -scrollAmount : scrollAmount,
      behavior: "smooth",
    });
    setTimeout(checkEpsScroll, 350);
  };

  useEffect(() => {
    checkEpsScroll();
    window.addEventListener("resize", checkEpsScroll);
    return () => window.removeEventListener("resize", checkEpsScroll);
  }, [seasonEpisodes, activeTab, checkEpsScroll]);

  // Cast horizontal scroll ref & helper
  const castScrollRef = useRef<HTMLDivElement>(null);
  const [castCanScrollLeft, setCastCanScrollLeft] = useState(false);
  const [castCanScrollRight, setCastCanScrollRight] = useState(false);
  const [isCastHovered, setIsCastHovered] = useState(false);

  const checkCastScroll = useCallback(() => {
    const el = castScrollRef.current;
    if (!el) return;
    setCastCanScrollLeft(el.scrollLeft > 10);
    setCastCanScrollRight(el.scrollLeft < el.scrollWidth - el.clientWidth - 10);
  }, []);

  useEffect(() => {
    checkCastScroll();
    window.addEventListener("resize", checkCastScroll);
    return () => window.removeEventListener("resize", checkCastScroll);
  }, [details.cast, checkCastScroll]);

  const scrollCast = (direction: "left" | "right") => {
    const el = castScrollRef.current;
    if (!el) return;
    el.scrollBy({
      left: direction === "left" ? -360 : 360,
      behavior: "smooth",
    });
    setTimeout(checkCastScroll, 350);
  };

  // Trailers horizontal scroll ref & helper
  const trailerScrollRef = useRef<HTMLDivElement>(null);
  const [trailerCanScrollLeft, setTrailerCanScrollLeft] = useState(false);
  const [trailerCanScrollRight, setTrailerCanScrollRight] = useState(false);
  const [isTrailersHovered, setIsTrailersHovered] = useState(false);

  const checkTrailerScroll = useCallback(() => {
    const el = trailerScrollRef.current;
    if (!el) return;
    setTrailerCanScrollLeft(el.scrollLeft > 10);
    setTrailerCanScrollRight(
      el.scrollLeft < el.scrollWidth - el.clientWidth - 10
    );
  }, []);

  useEffect(() => {
    checkTrailerScroll();
    window.addEventListener("resize", checkTrailerScroll);
    return () => window.removeEventListener("resize", checkTrailerScroll);
  }, [details.trailers, checkTrailerScroll]);

  const scrollTrailers = (direction: "left" | "right") => {
    const el = trailerScrollRef.current;
    if (!el) return;
    const scrollAmount = el.clientWidth * 0.75;
    el.scrollBy({
      left: direction === "left" ? -scrollAmount : scrollAmount,
      behavior: "smooth",
    });
    setTimeout(checkTrailerScroll, 350);
  };

  const handleShareClick = () => {
    if (onShare) {
      onShare();
    } else if (typeof window !== "undefined" && navigator.clipboard) {
      navigator.clipboard.writeText(window.location.href);
    }
    setCopiedToast(true);
    setTimeout(() => setCopiedToast(false), 2500);
  };

  const handleGraphTabClick = () => {
    setActiveTab("graph");
    if (!graphData && mediaId && fetchTvSeriesRatings) {
      setIsGraphLoading(true);
      fetchTvSeriesRatings(mediaId)
        .then((data) => setGraphData(data))
        .finally(() => setIsGraphLoading(false));
    }
  };

  const renderSlider = (title: string, items: SharedMediaSliderItem[]) => {
    if (renderMediaSlider) {
      return renderMediaSlider({ title, items });
    }
    const SliderComponent = MediaSlider as React.ComponentType<any>;
    return (
      <SliderComponent
        title={title}
        items={items}
        onSelectMedia={onSelectMedia}
        onPlayMedia={onSelectMedia}
        watchlist={watchlist}
        onToggleWatchlist={onToggleSliderWatchlist}
        renderImage={renderSliderImage}
        fetchLogo={fetchLogo}
      />
    );
  };

  const renderProviderLogo = useCallback(
    (src: string, alt: string) =>
      renderImage({
        src,
        alt,
        fill: true,
        sizes: "40px",
        className:
          "object-cover transition-transform duration-200 group-hover:scale-105",
      }),
    [renderImage]
  );

  return (
    <>
      {/* ========================================================
          HERO SECTION (CINEMATIC BACKDROP & BRAND GRADIENT)
          ======================================================== */}
      <section
        className={`relative w-full min-h-[580px] md:min-h-[660px] ${
          isTv ? "lg:min-h-[720px]" : ""
        } flex flex-col justify-end overflow-hidden`}
      >
        {details.backdrop && (
          <div className="absolute inset-0 w-full h-full pointer-events-none z-0">
            {renderImage({
              src: details.backdrop,
              alt: details.title,
              fill: true,
              priority: true,
              sizes: "100vw",
              className: "object-cover object-top",
            })}
            <div className="absolute inset-0 bg-gradient-to-r from-[#0e1013]/90 via-[#0e1013]/40 to-transparent" />
            <div
              className={`absolute inset-0 bg-gradient-to-t from-[#0e1013] ${
                isTv ? "via-[#0e1013]/50" : "via-[#0e1013]/30"
              } to-transparent`}
            />
          </div>
        )}

        <div className="relative z-10 w-full px-4 sm:px-6 lg:px-8 pt-24 pb-8 sm:pb-12 flex flex-col justify-end">
          <div className="w-full max-w-3xl lg:max-w-4xl xl:max-w-5xl">
            {/* Title / Wordmark / TMDB Logo */}
            {details.logo ? (
              <div className="relative h-14 sm:h-20 md:h-24 w-auto max-w-[280px] sm:max-w-[380px] md:max-w-[460px] mb-5 flex items-end">
                {renderImage({
                  src: details.logo,
                  alt: details.title,
                  width: 460,
                  height: 130,
                  priority: true,
                  unoptimized: true,
                  className:
                    "max-h-full w-auto max-w-full object-contain object-left filter drop-shadow-[0_4px_16px_rgba(0,0,0,0.95)]",
                })}
              </div>
            ) : (
              <h1 className="text-3xl sm:text-5xl md:text-6xl font-black text-white tracking-tight leading-[1.1] uppercase drop-shadow-[0_4px_16px_rgba(0,0,0,0.9)] mb-4">
                {details.title}
              </h1>
            )}

            {/* Badges Row */}
            <div className="flex items-center gap-2 sm:gap-3 text-xs sm:text-sm text-zinc-300 font-semibold mb-5 flex-wrap">
              <span className="px-2 py-0.5 rounded bg-black/60 border border-white/20 text-xs font-bold text-white uppercase">
                {details.certification || (isTv ? "TV-MA" : "PG-13")}
              </span>
              {details.rating > 0 && (
                <span className="text-amber-400 font-bold flex items-center gap-1">
                  ★ {details.rating.toFixed(1)}
                </span>
              )}
              {releaseYear && <span>{releaseYear}</span>}
              {isTv ? (
                <span>
                  {seasonCount} {seasonCount === 1 ? "Season" : "Seasons"}
                </span>
              ) : (
                details.runtime && <span>{details.runtime}</span>
              )}
              {details.genres && details.genres.length > 0 && (
                <span>{details.genres.join(", ")}</span>
              )}
            </div>

            {/* Action Buttons Row */}
            <div className="flex items-center gap-3 mb-6 flex-wrap">
              {/* 1. Watch Trailer Primary Button */}
              {details.trailers && details.trailers.length > 0 && (
                <button
                  type="button"
                  onClick={() => setActiveTrailer(details.trailers![0]!)}
                  className="inline-flex items-center gap-2 px-5 py-2 rounded-lg text-sm font-semibold bg-[#f2545b] hover:bg-[#d94048] text-white transition-colors duration-150 cursor-pointer shadow-lg shadow-[#f2545b]/30"
                >
                  <svg className="w-4 h-4 fill-white" viewBox="0 0 24 24">
                    <path d="M8 5v14l11-7z" />
                  </svg>
                  <span>Watch Trailer</span>
                </button>
              )}

              {/* 2. Add to Watchlist Circular Button */}
              <button
                type="button"
                onClick={onToggleWatchlist}
                className={`w-11 h-11 rounded-full flex items-center justify-center transition-all hover:scale-105 active:scale-95 cursor-pointer backdrop-blur-md shadow-md ${
                  isWatchlisted
                    ? "bg-[#f2545b] text-white shadow-[#f2545b]/30"
                    : "bg-white/10 hover:bg-white/20 text-white"
                }`}
                title={isWatchlisted ? "In Watchlist" : "Add to Watchlist"}
                aria-label={
                  isWatchlisted ? "In Watchlist" : "Add to Watchlist"
                }
              >
                {isWatchlisted ? (
                  <svg
                    className="w-5 h-5 text-white"
                    fill="none"
                    stroke="currentColor"
                    viewBox="0 0 24 24"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth="2.5"
                      d="M5 13l4 4L19 7"
                    />
                  </svg>
                ) : (
                  <svg
                    className="w-5 h-5 text-white"
                    fill="none"
                    stroke="currentColor"
                    viewBox="0 0 24 24"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth="2.5"
                      d="M12 4v16m8-8H4"
                    />
                  </svg>
                )}
              </button>

              {/* 3. Watch Trailer Circular Button */}
              {details.trailers && details.trailers.length > 0 && (
                <button
                  type="button"
                  onClick={() => setActiveTrailer(details.trailers![0]!)}
                  className="w-11 h-11 rounded-full bg-white/10 hover:bg-white/20 text-white flex items-center justify-center transition-all hover:scale-105 active:scale-95 cursor-pointer backdrop-blur-md shadow-md"
                  title="Watch Trailer"
                  aria-label="Watch Trailer"
                >
                  <svg
                    className="w-5 h-5 text-white"
                    fill="none"
                    stroke="currentColor"
                    viewBox="0 0 24 24"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth="2"
                      d="M15 10l4.553-2.276A1 1 0 0121 8.618v6.764a1 1 0 01-1.447.894L15 14M5 18h8a2 2 0 002-2V8a2 2 0 00-2-2H5a2 2 0 00-2 2v8a2 2 0 002 2z"
                    />
                  </svg>
                </button>
              )}

              {/* 4. Share Circular Button */}
              <button
                type="button"
                onClick={handleShareClick}
                className="w-11 h-11 rounded-full bg-white/10 hover:bg-white/20 text-white flex items-center justify-center transition-all hover:scale-105 active:scale-95 cursor-pointer relative shadow-md backdrop-blur-md"
                title="Share link"
                aria-label="Share link"
              >
                <svg
                  className="w-5 h-5 text-white"
                  fill="none"
                  stroke="currentColor"
                  viewBox="0 0 24 24"
                >
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth="2"
                    d="M8.684 13.342C8.886 12.938 9 12.482 9 12c0-.482-.114-.938-.316-1.342m0 2.684a3 3 0 110-2.684m0 2.684l6.632 3.316m-6.632-6l6.632-3.316m0 0a3 3 0 105.367-2.684 3 3 0 00-5.367 2.684zm0 9.316a3 3 0 105.368 2.684 3 3 0 00-5.368-2.684z"
                  />
                </svg>
                {copiedToast && (
                  <span className="absolute -top-7 left-1/2 -translate-x-1/2 bg-white text-black text-[10px] font-bold px-2 py-0.5 rounded shadow whitespace-nowrap">
                    Copied!
                  </span>
                )}
              </button>
            </div>

            {/* Synopsis Paragraph */}
            {details.overview && (
              <p className="text-sm sm:text-base text-zinc-300 leading-relaxed max-w-3xl lg:max-w-4xl xl:max-w-5xl mb-3">
                {details.overview}
              </p>
            )}

            {/* Director / Creator */}
            {details.director && (
              <p className="text-xs sm:text-sm text-zinc-400 font-medium">
                {isTv ? "Created by" : "Directed by"}{" "}
                <span className="text-white font-semibold">
                  {details.director}
                </span>
              </p>
            )}
          </div>
        </div>
      </section>

      {/* ========================================================
          TV SERIES: EPISODES, SERIES GRAPH & WHERE TO WATCH TABS
          MOVIE: WHERE TO WATCH SECTION
          ======================================================== */}
      {isTv ? (
        <section className="w-full px-4 sm:px-6 lg:px-8 py-8">
          {/* Navigation Tabs Bar */}
          <div className="flex items-center gap-6 sm:gap-8 border-b border-white/10 mb-6 overflow-x-auto no-scrollbar">
            <button
              type="button"
              onClick={() => setActiveTab("episodes")}
              className={`pb-3 text-xs sm:text-sm font-medium transition-colors relative cursor-pointer whitespace-nowrap ${
                activeTab === "episodes"
                  ? "text-white after:absolute after:bottom-0 after:left-0 after:right-0 after:h-0.5 after:bg-white"
                  : "text-zinc-400 hover:text-white"
              }`}
            >
              Episodes
            </button>

            <button
              type="button"
              onClick={handleGraphTabClick}
              className={`pb-3 text-xs sm:text-sm font-medium transition-colors relative cursor-pointer whitespace-nowrap ${
                activeTab === "graph"
                  ? "text-white after:absolute after:bottom-0 after:left-0 after:right-0 after:h-0.5 after:bg-white"
                  : "text-zinc-400 hover:text-white"
              }`}
            >
              Series graph
            </button>

            <button
              type="button"
              onClick={() => setActiveTab("watch")}
              className={`pb-3 text-xs sm:text-sm font-medium transition-colors relative cursor-pointer whitespace-nowrap ${
                activeTab === "watch"
                  ? "text-white after:absolute after:bottom-0 after:left-0 after:right-0 after:h-0.5 after:bg-white"
                  : "text-zinc-400 hover:text-white"
              }`}
            >
              Where to watch
            </button>
          </div>

          {/* TAB 1: EPISODES */}
          {activeTab === "episodes" && (
            <div>
              {/* Season Selection Row */}
              <div className="mb-5">
                {details.seasons &&
                  details.seasons.filter((s) => s.seasonNumber > 0).length >
                    0 && (
                    <SeasonTabsList
                      seasons={details.seasons}
                      selectedSeason={selectedSeason}
                      onSelectSeason={setSelectedSeason}
                      variant="inline"
                    />
                  )}
              </div>

              {/* Horizontal Episode Carousel with Hover Navigation Arrows */}
              <div className="relative group/episodes w-full">
                {canScrollEpsLeft && (
                  <button
                    type="button"
                    onClick={() => scrollEpisodes("left")}
                    aria-label="Scroll episodes left"
                    className="absolute left-1 sm:left-2 top-[35%] -translate-y-1/2 z-20 w-10 h-10 rounded-full bg-black/80 hover:bg-black text-white flex items-center justify-center opacity-0 group-hover/episodes:opacity-100 transition-all backdrop-blur-md border border-white/20 shadow-2xl hover:scale-110 cursor-pointer"
                  >
                    <svg
                      className="w-5 h-5"
                      fill="none"
                      stroke="currentColor"
                      viewBox="0 0 24 24"
                    >
                      <path
                        strokeLinecap="round"
                        strokeLinejoin="round"
                        strokeWidth="2.5"
                        d="M15 19l-7-7 7-7"
                      />
                    </svg>
                  </button>
                )}

                <div
                  ref={episodesScrollRef}
                  onScroll={checkEpsScroll}
                  className="flex items-start gap-4 overflow-x-auto no-scrollbar scroll-smooth py-2"
                  style={{ scrollbarWidth: "none", msOverflowStyle: "none" }}
                >
                  {isEpisodesLoading ? (
                    Array.from({ length: 6 }).map((_, i) => (
                      <div
                        key={i}
                        className="flex-shrink-0 w-[240px] sm:w-[280px] md:w-[320px] animate-pulse"
                      >
                        <div className="w-full aspect-video rounded-lg sm:rounded-xl bg-zinc-800/60 mb-2.5" />
                        <div className="h-4 bg-zinc-800 rounded w-3/4 mb-1.5" />
                        <div className="h-3 bg-zinc-800/60 rounded w-full" />
                      </div>
                    ))
                  ) : seasonEpisodes.length > 0 ? (
                    seasonEpisodes.map((ep) => (
                      <div
                        key={ep.id}
                        onClick={() =>
                          onSelectEpisode?.(selectedSeason, ep.episodeNumber)
                        }
                        className="flex-shrink-0 w-[240px] sm:w-[280px] md:w-[320px] group/card cursor-pointer"
                      >
                        {/* 16:9 Thumbnail Container */}
                        <div className="relative w-full aspect-video rounded-lg sm:rounded-xl overflow-hidden bg-zinc-900">
                          {ep.still ? (
                            renderImage({
                              src: ep.still,
                              alt: ep.name,
                              fill: true,
                              sizes:
                                "(max-width: 640px) 240px, (max-width: 768px) 280px, 320px",
                              className:
                                "object-cover object-center transition-opacity duration-200 group-hover/card:opacity-80",
                            })
                          ) : (
                            <div className="w-full h-full flex items-center justify-center text-xs text-zinc-500 bg-zinc-900">
                              No Preview Available
                            </div>
                          )}

                          <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-transparent to-transparent opacity-0 group-hover/card:opacity-100 transition-opacity duration-200 pointer-events-none" />
                          <div className="absolute bottom-2.5 left-2.5 opacity-0 group-hover/card:opacity-100 transition-opacity duration-150 flex items-center gap-1.5 z-10">
                            <svg
                              className="w-3.5 h-3.5 fill-white drop-shadow"
                              viewBox="0 0 24 24"
                            >
                              <path d="M8 5v14l11-7z" />
                            </svg>
                            <span className="text-[11px] font-semibold text-white drop-shadow">
                              Play
                            </span>
                          </div>
                        </div>

                        {/* Episode Title & Runtime */}
                        <div className="mt-2.5">
                          <h4 className="text-xs sm:text-sm font-bold text-white group-hover/card:text-zinc-300 transition-colors truncate">
                            {ep.episodeNumber}.{" "}
                            {ep.name || `Episode ${ep.episodeNumber}`}{" "}
                            {ep.runtime > 0 ? `(${ep.runtime}m)` : ""}
                          </h4>
                          {ep.overview && (
                            <p className="text-[11px] text-zinc-400 line-clamp-2 leading-relaxed mt-1">
                              {ep.overview}
                            </p>
                          )}
                        </div>
                      </div>
                    ))
                  ) : (
                    <p className="text-zinc-400 text-xs py-8">
                      No episodes found for this season.
                    </p>
                  )}
                </div>

                {canScrollEpsRight && (
                  <button
                    type="button"
                    onClick={() => scrollEpisodes("right")}
                    aria-label="Scroll episodes right"
                    className="absolute right-1 sm:right-2 top-[35%] -translate-y-1/2 z-20 w-10 h-10 rounded-full bg-black/80 hover:bg-black text-white flex items-center justify-center opacity-0 group-hover/episodes:opacity-100 transition-all backdrop-blur-md border border-white/20 shadow-2xl hover:scale-110 cursor-pointer"
                  >
                    <svg
                      className="w-5 h-5"
                      fill="none"
                      stroke="currentColor"
                      viewBox="0 0 24 24"
                    >
                      <path
                        strokeLinecap="round"
                        strokeLinejoin="round"
                        strokeWidth="2.5"
                        d="M9 5l7 7-7 7"
                      />
                    </svg>
                  </button>
                )}
              </div>
            </div>
          )}

          {/* TAB 2: SERIES GRAPH */}
          {activeTab === "graph" && (
            <div className="py-2">
              {isGraphLoading ? (
                <div className="space-y-4 py-2 animate-pulse">
                  <div className="flex items-center justify-between gap-4">
                    <div className="h-4 w-72 rounded bg-zinc-800/70" />
                    <div className="h-4 w-20 rounded bg-zinc-800/60" />
                  </div>
                  <div className="h-11 w-full rounded-xl bg-zinc-900/80" />
                  <div className="space-y-2 pt-1">
                    {[0, 1, 2].map((rowIdx) => (
                      <div key={rowIdx} className="flex items-center gap-2">
                        <div className="w-10 h-11 rounded-lg bg-zinc-800/40 shrink-0" />
                        {[0, 1, 2, 3, 4, 5, 6].map((colIdx) => (
                          <div
                            key={colIdx}
                            className="w-14 h-11 rounded-lg bg-zinc-800/60 shrink-0"
                          />
                        ))}
                      </div>
                    ))}
                  </div>
                </div>
              ) : graphData ? (
                <SeriesRatingsGraph
                  data={graphData}
                  seriesId={mediaId}
                  onSelectEpisode={onSelectEpisode}
                />
              ) : (
                <div className="py-12 text-center text-zinc-400 text-xs">
                  Ratings graph unavailable for this series.
                </div>
              )}
            </div>
          )}

          {/* TAB 3: WHERE TO WATCH */}
          {activeTab === "watch" && (
            <div className="py-2">
              <WatchProviders
                mediaId={mediaId}
                mediaType="tv"
                fetchWatchProviders={fetchWatchProviders}
                renderLogo={renderProviderLogo}
                onOpenLink={onOpenExternalLink}
              />
            </div>
          )}
        </section>
      ) : (
        <section className="w-full px-4 sm:px-6 lg:px-8 py-6">
          <h3 className="text-base sm:text-lg font-bold text-white mb-4">
            Where to Watch
          </h3>
          <WatchProviders
            mediaId={mediaId}
            mediaType="movie"
            fetchWatchProviders={fetchWatchProviders}
            renderLogo={renderProviderLogo}
            onOpenLink={onOpenExternalLink}
          />
        </section>
      )}

      {/* ========================================================
          CAST & CREW + TRAILERS & EXTRAS
          ======================================================== */}
      {((details.cast && details.cast.length > 0) ||
        (details.trailers && details.trailers.length > 0)) && (
        <section className="w-full px-4 sm:px-6 lg:px-8 py-8">
          <div className="space-y-8">
            {/* Cast & Crew Horizontal Slider */}
            {details.cast && details.cast.length > 0 && (
              <div>
                <div className="flex items-center justify-between mb-4">
                  <h3 className="text-base sm:text-lg font-bold text-white">
                    Cast &amp; Crew
                  </h3>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => scrollCast("left")}
                      disabled={!castCanScrollLeft}
                      aria-label="Scroll cast left"
                      className="w-8 h-8 rounded-full bg-zinc-800/80 hover:bg-zinc-700 disabled:opacity-30 disabled:cursor-not-allowed text-zinc-300 hover:text-white transition-all flex items-center justify-center border border-white/10 cursor-pointer shadow-sm active:scale-95"
                    >
                      <svg
                        className="w-4 h-4"
                        fill="none"
                        stroke="currentColor"
                        viewBox="0 0 24 24"
                      >
                        <path
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          strokeWidth="2.5"
                          d="M15 19l-7-7 7-7"
                        />
                      </svg>
                    </button>
                    <button
                      type="button"
                      onClick={() => scrollCast("right")}
                      disabled={!castCanScrollRight}
                      aria-label="Scroll cast right"
                      className="w-8 h-8 rounded-full bg-zinc-800/80 hover:bg-zinc-700 disabled:opacity-30 disabled:cursor-not-allowed text-zinc-300 hover:text-white transition-all flex items-center justify-center border border-white/10 cursor-pointer shadow-sm active:scale-95"
                    >
                      <svg
                        className="w-4 h-4"
                        fill="none"
                        stroke="currentColor"
                        viewBox="0 0 24 24"
                      >
                        <path
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          strokeWidth="2.5"
                          d="M9 5l7 7-7 7"
                        />
                      </svg>
                    </button>
                  </div>
                </div>
                <div
                  className="relative"
                  onMouseEnter={() => setIsCastHovered(true)}
                  onMouseLeave={() => setIsCastHovered(false)}
                >
                  {castCanScrollLeft && isCastHovered && (
                    <button
                      type="button"
                      onClick={() => scrollCast("left")}
                      aria-label="Scroll cast left"
                      className="absolute left-0 top-1/2 -translate-y-1/2 z-20 w-8 h-8 rounded-full bg-[#18191c]/90 border border-white/15 text-white flex items-center justify-center transition-opacity duration-150 cursor-pointer"
                    >
                      <svg
                        className="w-4 h-4"
                        fill="none"
                        stroke="currentColor"
                        viewBox="0 0 24 24"
                      >
                        <path
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          strokeWidth="2.5"
                          d="M15 19l-7-7 7-7"
                        />
                      </svg>
                    </button>
                  )}
                  <div
                    ref={castScrollRef}
                    onScroll={checkCastScroll}
                    className="flex items-start gap-4 sm:gap-6 overflow-x-auto no-scrollbar py-2 scroll-smooth"
                    style={{ scrollbarWidth: "none", msOverflowStyle: "none" }}
                  >
                    {details.cast.map((member) => (
                      <div
                        key={member.id}
                        className="flex-shrink-0 flex flex-col items-center w-20 sm:w-24 text-center group cursor-pointer"
                      >
                        <div className="relative w-20 h-20 sm:w-24 sm:h-24 rounded-full overflow-hidden bg-zinc-800 border border-white/10 group-hover:border-white/40 transition-all">
                          {member.profileUrl ? (
                            renderImage({
                              src: member.profileUrl,
                              alt: member.name,
                              fill: true,
                              sizes: "96px",
                              className:
                                "object-cover object-center group-hover:scale-105 transition-transform duration-200",
                            })
                          ) : (
                            <div className="w-full h-full flex items-center justify-center text-zinc-400 text-xs font-bold bg-zinc-800">
                              {member.name.charAt(0)}
                            </div>
                          )}
                        </div>
                        <p className="mt-2 text-xs sm:text-sm font-semibold text-white truncate w-full group-hover:text-zinc-200 transition-colors">
                          {member.name}
                        </p>
                        <p className="text-[11px] text-zinc-400 truncate w-full">
                          {member.character}
                        </p>
                      </div>
                    ))}
                  </div>
                  {castCanScrollRight && isCastHovered && (
                    <button
                      type="button"
                      onClick={() => scrollCast("right")}
                      aria-label="Scroll cast right"
                      className="absolute right-0 top-1/2 -translate-y-1/2 z-20 w-8 h-8 rounded-full bg-[#18191c]/90 border border-white/15 text-white flex items-center justify-center transition-opacity duration-150 cursor-pointer"
                    >
                      <svg
                        className="w-4 h-4"
                        fill="none"
                        stroke="currentColor"
                        viewBox="0 0 24 24"
                      >
                        <path
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          strokeWidth="2.5"
                          d="M9 5l7 7-7 7"
                        />
                      </svg>
                    </button>
                  )}
                </div>
              </div>
            )}

            {/* Trailers & Extras */}
            {details.trailers && details.trailers.length > 0 && (
              <div>
                <h3 className="text-base sm:text-lg font-bold text-white mb-4">
                  Trailers &amp; Extras
                </h3>
                <div
                  className="relative"
                  onMouseEnter={() => setIsTrailersHovered(true)}
                  onMouseLeave={() => setIsTrailersHovered(false)}
                >
                  {trailerCanScrollLeft && isTrailersHovered && (
                    <button
                      type="button"
                      onClick={() => scrollTrailers("left")}
                      aria-label="Scroll trailers left"
                      className="absolute left-0 top-[40%] -translate-y-1/2 z-20 w-9 h-9 rounded-full bg-[#18191c]/90 border border-white/15 text-white flex items-center justify-center transition-opacity duration-150 cursor-pointer"
                    >
                      <svg
                        className="w-4 h-4"
                        fill="none"
                        stroke="currentColor"
                        viewBox="0 0 24 24"
                      >
                        <path
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          strokeWidth="2.5"
                          d="M15 19l-7-7 7-7"
                        />
                      </svg>
                    </button>
                  )}
                  <div
                    ref={trailerScrollRef}
                    onScroll={checkTrailerScroll}
                    className="flex items-start gap-4 overflow-x-auto no-scrollbar py-2 scroll-smooth"
                    style={{ scrollbarWidth: "none", msOverflowStyle: "none" }}
                  >
                    {details.trailers.map((trailer) => (
                      <div
                        key={trailer.id}
                        onClick={() => setActiveTrailer(trailer)}
                        className="flex-shrink-0 w-[220px] sm:w-[260px] md:w-[280px] cursor-pointer group/trailer"
                      >
                        <div className="relative w-full aspect-video rounded-xl overflow-hidden bg-zinc-900">
                          {renderImage({
                            src: trailer.thumbnail,
                            alt: trailer.name,
                            fill: true,
                            sizes:
                              "(max-width: 640px) 220px, (max-width: 768px) 260px, 280px",
                            className:
                              "object-cover object-center transition-opacity duration-200 group-hover/trailer:opacity-80",
                          })}
                          <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-transparent to-transparent opacity-0 group-hover/trailer:opacity-100 transition-opacity duration-200 pointer-events-none" />
                          <div className="absolute bottom-2.5 left-2.5 opacity-0 group-hover/trailer:opacity-100 transition-opacity duration-150 flex items-center gap-1.5 z-10">
                            <svg
                              className="w-3.5 h-3.5 fill-white drop-shadow"
                              viewBox="0 0 24 24"
                            >
                              <path d="M8 5v14l11-7z" />
                            </svg>
                            <span className="text-[11px] font-semibold text-white drop-shadow">
                              Play
                            </span>
                          </div>
                        </div>
                        <p className="mt-2 text-xs sm:text-sm font-semibold text-white truncate group-hover/trailer:text-zinc-200 transition-colors">
                          {trailer.name}
                        </p>
                        <p className="text-[11px] text-zinc-400 font-medium">
                          {trailer.type || "Trailer"}
                        </p>
                      </div>
                    ))}
                  </div>
                  {trailerCanScrollRight && isTrailersHovered && (
                    <button
                      type="button"
                      onClick={() => scrollTrailers("right")}
                      aria-label="Scroll trailers right"
                      className="absolute right-0 top-[40%] -translate-y-1/2 z-20 w-9 h-9 rounded-full bg-[#18191c]/90 border border-white/15 text-white flex items-center justify-center transition-opacity duration-150 cursor-pointer"
                    >
                      <svg
                        className="w-4 h-4"
                        fill="none"
                        stroke="currentColor"
                        viewBox="0 0 24 24"
                      >
                        <path
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          strokeWidth="2.5"
                          d="M9 5l7 7-7 7"
                        />
                      </svg>
                    </button>
                  )}
                </div>
              </div>
            )}
          </div>
        </section>
      )}

      {/* ========================================================
          RECOMMENDATIONS / CAST WORKS / STUDIO WORKS
          ======================================================== */}
      <section className="w-full py-4">
        <div className="space-y-2">
          {details.recommendations && details.recommendations.length > 0 && (
            renderSlider("Titles You Might Like on Kino", details.recommendations)
          )}

          {details.castWorks && details.castWorks.length > 0 && (
            renderSlider("More From This Cast & Crew", details.castWorks)
          )}

          {details.studioWorks && details.studioWorks.length > 0 && (
            renderSlider(
              details.studioName
                ? `More From ${details.studioName}`
                : "More From This Studio",
              details.studioWorks
            )
          )}
        </div>
      </section>

      {/* ========================================================
          TRAILER VIDEO MODAL
          ======================================================== */}
      {activeTrailer && (
        <div
          className="fixed inset-0 z-50 bg-black/90 backdrop-blur-md flex items-center justify-center p-4 sm:p-6 animate-fadeIn"
          onClick={() => setActiveTrailer(null)}
        >
          <div
            className="relative w-full max-w-4xl aspect-video bg-black rounded-2xl overflow-hidden shadow-2xl border border-white/20"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              type="button"
              onClick={() => setActiveTrailer(null)}
              className="absolute top-3 right-3 z-10 w-9 h-9 rounded-full bg-black/80 hover:bg-black text-white flex items-center justify-center border border-white/30 transition-all cursor-pointer"
              aria-label="Close trailer"
            >
              <svg
                className="w-5 h-5"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth="2.5"
                  d="M6 18L18 6M6 6l12 12"
                />
              </svg>
            </button>
            <iframe
              src={`${trailerEmbedBaseUrl}/${activeTrailer.key}?autoplay=1`}
              title={activeTrailer.name}
              allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
              allowFullScreen
              className="w-full h-full border-0"
            />
          </div>
        </div>
      )}
    </>
  );
}
