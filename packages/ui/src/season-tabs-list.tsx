import React, { useRef, useState, useEffect, useCallback } from "react";

export interface SharedFormattedSeason {
  id?: number;
  seasonNumber: number;
  name?: string;
  episodeCount?: number;
  poster?: string | null;
}

export interface SeasonTabsListProps {
  seasons: SharedFormattedSeason[];
  selectedSeason: number;
  onSelectSeason: (seasonNumber: number) => void;
  variant?: "inline" | "pills";
}

export function SeasonTabsList({
  seasons,
  selectedSeason,
  onSelectSeason,
  variant = "inline",
}: SeasonTabsListProps): React.ReactElement | null {
  const scrollRef = useRef<HTMLDivElement>(null);
  const [canScrollLeft, setCanScrollLeft] = useState(false);
  const [canScrollRight, setCanScrollRight] = useState(false);

  const validSeasons = seasons.filter((s) => s.seasonNumber > 0);

  const checkScroll = useCallback(() => {
    const el = scrollRef.current;
    if (!el) return;
    setCanScrollLeft(el.scrollLeft > 4);
    setCanScrollRight(el.scrollLeft < el.scrollWidth - el.clientWidth - 4);
  }, []);

  useEffect(() => {
    checkScroll();
    const el = scrollRef.current;
    window.addEventListener("resize", checkScroll);

    let observer: ResizeObserver | null = null;
    if (el && typeof ResizeObserver !== "undefined") {
      observer = new ResizeObserver(checkScroll);
      observer.observe(el);
    }

    return () => {
      window.removeEventListener("resize", checkScroll);
      observer?.disconnect();
    };
  }, [validSeasons.length, checkScroll]);

  const scroll = (direction: "left" | "right") => {
    const el = scrollRef.current;
    if (!el) return;
    const scrollAmount = Math.max(el.clientWidth * 0.65, 200);
    el.scrollBy({
      left: direction === "left" ? -scrollAmount : scrollAmount,
      behavior: "smooth",
    });
    setTimeout(checkScroll, 350);
  };

  if (validSeasons.length === 0) {
    return null;
  }

  return (
    <div className="relative flex items-center w-full min-w-0">
      {canScrollLeft && (
        <button
          type="button"
          onClick={() => scroll("left")}
          aria-label="Scroll seasons left"
          className="shrink-0 mr-2 w-8 h-8 rounded-full bg-[#18191c]/95 border border-white/15 text-white flex items-center justify-center shadow-lg hover:bg-[#282a30] hover:scale-105 active:scale-95 transition-all cursor-pointer"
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
        ref={scrollRef}
        onScroll={checkScroll}
        className={`flex-1 min-w-0 flex items-center overflow-x-auto no-scrollbar scroll-smooth ${
          variant === "pills"
            ? "gap-2 py-0.5"
            : "gap-5 sm:gap-6 py-1 text-xs sm:text-sm"
        }`}
        style={{ scrollbarWidth: "none", msOverflowStyle: "none" }}
      >
        {validSeasons.map((season) => {
          const isSelected = season.seasonNumber === selectedSeason;
          if (variant === "pills") {
            return (
              <button
                key={season.id ?? season.seasonNumber}
                type="button"
                onClick={() => onSelectSeason(season.seasonNumber)}
                className={`px-4 py-2 rounded-xl text-xs font-bold transition-all cursor-pointer whitespace-nowrap shrink-0 ${
                  isSelected
                    ? "bg-white text-black shadow-lg shadow-white/10"
                    : "bg-white/10 hover:bg-white/20 text-zinc-300 hover:text-white"
                }`}
              >
                Season {season.seasonNumber}
              </button>
            );
          }

          return (
            <button
              key={season.id ?? season.seasonNumber}
              type="button"
              onClick={() => onSelectSeason(season.seasonNumber)}
              className={`transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                isSelected
                  ? "text-white font-bold"
                  : "text-zinc-400 hover:text-zinc-200 font-medium"
              }`}
            >
              Season {season.seasonNumber}
            </button>
          );
        })}
      </div>

      {canScrollRight && (
        <button
          type="button"
          onClick={() => scroll("right")}
          aria-label="Scroll seasons right"
          className="shrink-0 ml-2 w-8 h-8 rounded-full bg-[#18191c]/95 border border-white/15 text-white flex items-center justify-center shadow-lg hover:bg-[#282a30] hover:scale-105 active:scale-95 transition-all cursor-pointer"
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
  );
}
