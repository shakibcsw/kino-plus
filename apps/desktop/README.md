# Kino Plus Desktop (`apps/desktop`)

Native desktop application for **Kino Plus** built with **Electron 30**, **Vite 5**, **React 18**, **Tailwind CSS v4**, and shared UI components from [`@repo/ui`](../../packages/ui).

---

## Features

- **Custom Desktop Chrome**: Frameless Electron window with draggable titlebar, native window controls, and sidebar navigation.
- **Full Catalog Views**: Home, Movies, TV Shows, Anime, Categories, Watchlist, and Account & Sessions views.
- **Unified Movie & TV Details**: Powered by `@repo/ui/media-details-view` to match the web experience:
  - Hero backdrop, title logo, rating/certification badges, Watch Trailer modal, Watchlist toggle, and Share action.
  - Inline TV series tabs for **Episodes** (season tabs + episode carousel), **Series graph** (episode rating heatmap), and **Where to watch** (opens provider links via Electron `shell.openExternal`).
  - Cast & Crew, Trailers & Extras, and related title rails.
- **Desktop Google OAuth**: Launches system browser authentication and receives tokens via a local loopback HTTP server (`127.0.0.1:45678/callback`) or the `kinoplus://` OS deep-link protocol.

---

## Getting Started

### Prerequisites

- Ensure `apps/api` is running (defaults to `http://localhost:5000`, configurable via `VITE_API_URL`).

### Development

From the repository root:

```bash
pnpm turbo run dev --filter=desktop
```

Or from `apps/desktop`:

```bash
pnpm dev
```

### Scripts

| Script | Description |
| :--- | :--- |
| `pnpm dev` | Start Vite + Electron in development mode |
| `pnpm build:vite` | Type-check and build renderer + Electron main/preload bundles |
| `pnpm build` | Build bundles and package desktop installers with `electron-builder` |
| `pnpm check-types` | Run `tsc --noEmit` |
| `pnpm lint` | Run ESLint across TypeScript/TSX sources |
| `pnpm preview` | Preview built Vite renderer |

---

## Project Structure

```text
apps/desktop/
├── electron/
│   ├── main.ts               # BrowserWindow lifecycle, loopback OAuth server, deep-link IPC
│   └── preload.ts            # Context bridge exposing ipcRenderer helpers
└── src/
    ├── components/           # Sidebar, MediaRail, WatchProviders, SeriesRatingsGraph, etc.
    ├── lib/                  # Backend API client, token refresh, categories
    ├── views/                # Home, Movies, TV Shows, Anime, Categories, Watchlist, Details, Profile
    ├── App.tsx               # Root desktop shell & navigation state
    └── types.ts              # Desktop TypeScript interfaces
```
