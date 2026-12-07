# Kino Plus Mobile (`apps/mobile`)

Cross-platform mobile application for **Kino Plus** (Android & iOS) built with **Expo SDK 58**, **React Native 0.88**, **Expo Router**, and **NativeWind v4**.

---

## Features

- **Tabbed Navigation**: Home, Movies, TV Shows, Categories, and Settings (`src/app/(tabs)`).
- **Rich Movie & TV Details (`src/app/details/[id].tsx`)**:
  - Cinematic hero backdrop, title logo, rating, genres, Watch Trailer launcher, Watchlist toggle (`Watchlist` / `Saved`), and native Share sheet.
  - Inline TV series **Episodes** browser with season selector and **Series Graph** ratings heatmap.
  - **Where to Watch** streaming/rent/buy providers, Cast & Crew, Trailers & Extras, and related title rails.
- **Search & Voice Search**: Full catalog search with voice recognition (`expo-speech-recognition`) and search history.
- **Watchlist & Account**: Dedicated Watchlist screen (`/watchlist`), Account management (`/account`), Device Sessions manager (`/devices`), and TV QR scanner (`/components/tv-qr-scanner.tsx`).
- **Authentication**: Native Google Sign-In (`@react-native-google-signin/google-signin`) with JWT tokens stored in `expo-secure-store`.

---

## Getting Started

### Prerequisites

- Node.js `>=24`, `pnpm`, and Android Studio / Xcode (or Expo Go / development build).
- Running instance of `apps/api` configured in `apps/mobile/src/constants/api.ts`.

### Development

From the repository root:

```bash
pnpm turbo run dev --filter=mobile
```

Or from `apps/mobile`:

```bash
pnpm start          # Start Expo dev server
pnpm android        # Build & run on Android
pnpm ios            # Build & run on iOS
pnpm web            # Run Expo web target
```

> **Windows Note:** If Android CMake path limits cause native build errors, run `pnpm run fix:android` from the repository root (or inside `apps/mobile`).

---

## Project Structure

```text
apps/mobile/src/
├── app/
│   ├── (tabs)/               # Home, Movies, TV Shows, Categories, Settings tabs
│   ├── category/[category].tsx
│   ├── details/[id].tsx      # Movie & TV details screen
│   ├── account.tsx           # Account & profile management
│   ├── devices.tsx           # Active sessions management
│   ├── search.tsx            # Search & voice search
│   └── watchlist.tsx         # Saved watchlist screen
├── components/               # Reusable mobile components (SeriesRatingsGraph, WatchProviders, etc.)
├── constants/                # API URLs, auth config, theme tokens
├── context/                  # Auth, UserData, and tab-bar visibility contexts
├── services/                 # API client, Google auth, movies, sessions, SecureStore
└── utils/                    # Cache manager, country utils, structured logger
```
