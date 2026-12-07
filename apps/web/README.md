# Kino Plus Web (`apps/web`)

The **Kino Plus** web application built with **Next.js 16 (App Router)**, **React 19**, **Tailwind CSS v4**, and shared UI primitives from [`@repo/ui`](../../packages/ui).

---

## Features

- **Home & Discovery**: Curated rails for trending titles, binge-worthy shows, trailers, genres, and leaving-soon titles.
- **Dedicated Catalogs**: Browse views for Movies (`/movies`), TV Shows (`/tv`), Anime (`/anime`), Categories (`/categories` & `/category`), and instant Search (`/search`).
- **Unified Movie & TV Details**: Shared `@repo/ui/media-details-view` experience featuring:
  - Backdrop hero with title logo, content rating, score, runtime/seasons, genres, Watch Trailer modal, Watchlist toggle, and Share link.
  - Inline TV series tabs for **Episodes** (season tabs + episode carousel), **Series graph** (episode rating heatmap), and **Where to watch** (streaming/rent/buy providers).
  - Cast & Crew, Trailers & Extras, and related title sliders.
- **Watchlist & Account Management**: Persistent watchlist (`/watchlist`), profile settings (`/account`), and active device sessions (`/account/sessions`).
- **Authentication**: Google OAuth via `apps/api` with automatic token refresh.

---

## Getting Started

### Prerequisites

- Run the Kino Plus backend API (`apps/api`) locally or point `NEXT_PUBLIC_API_URL` to a running instance (defaults to `http://localhost:5000`).

### Development

From the repository root:

```bash
pnpm turbo run dev --filter=web
```

Or from `apps/web`:

```bash
pnpm dev
```

Open [http://localhost:3000](http://localhost:3000) in your browser.

### Scripts

| Script | Description |
| :--- | :--- |
| `pnpm dev` | Start Next.js development server |
| `pnpm build` | Create production Next.js build |
| `pnpm start` | Start production server |
| `pnpm check-types` | Run `tsc --noEmit` |
| `pnpm lint` | Run ESLint |

---

## Project Structure

```text
apps/web/src/
├── app/
│   ├── account/              # Profile & device session management pages
│   ├── anime/                # Anime discovery page
│   ├── auth/callback/        # OAuth callback handler
│   ├── categories/           # Genre overview
│   ├── category/             # Filtered category listing
│   ├── movie/[id]/           # Movie details page
│   ├── movies/               # Movies catalog page
│   ├── search/               # Search results page
│   ├── tv/                   # TV shows catalog page
│   ├── tv/[id]/              # TV series details page
│   └── watchlist/            # Personal watchlist page
├── components/               # Web wrappers around @repo/ui & web-specific UI
├── context/                  # AuthContext & UserDataContext
└── lib/                      # API clients, auth helpers, categories, TMDb helpers
```
