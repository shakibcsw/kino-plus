<div align="center">

# Kino Plus 🎬

**Your Unified Multi-Platform Entertainment Ecosystem**

Discover, track, and stream movies, TV series, and anime seamlessly across Web, Mobile, and Desktop.

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](./LICENSE)
[![Turborepo](https://img.shields.io/badge/monorepo-Turborepo-ef4444.svg)](https://turbo.build/)
[![pnpm](https://img.shields.io/badge/package__manager-pnpm-f69220.svg)](https://pnpm.io/)
[![Node.js](https://img.shields.io/badge/node-%3E%3D24-brightgreen.svg)](https://nodejs.org/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.x%20%7C%207.x-blue.svg)](https://www.typescriptlang.org/)

</div>

---

## 🌟 Overview

**Kino Plus** is an all-in-one entertainment platform designed to deliver a smooth and consistent media discovery, watchlist tracking, and viewing experience. Powered by a high-performance **Turborepo** monorepo, Kino Plus shares core business logic, design tokens, and UI components across Web, Mobile, and Desktop clients backed by a dedicated scalable API.

---

## Architecture

```mermaid
flowchart TD
    subgraph Clients["Kino Plus Clients"]
        Web["Web App<br/>(Next.js)"]
        Mobile["Mobile App<br/>(Expo / React Native)"]
        Desktop["Desktop App<br/>(Electron)"]
        SharedUI["Shared UI package<br/>(@repo/ui)"]
        Web --- SharedUI
        Mobile --- SharedUI
        Desktop --- SharedUI
    end

    subgraph Backend["Kino Plus API (Express)"]
        API["REST API"]
        Auth["Google OAuth<br/>JWT & device sessions"]
        Media["Media discovery & search"]
        UserData["Watchlist, history & user data"]
        Storage["S3-compatible storage service"]
    end

    Database[("PostgreSQL")]
    TMDb["TMDb API<br/>(catalog, ratings & providers)"]
    Google["Google OAuth"]
    ObjectStore[("S3-compatible storage")]

    Web --> API
    Mobile --> API
    Desktop --> API
    API --> Auth
    Auth <--> Google
    API --> Media
    Media <--> TMDb
    API --> UserData
    UserData <--> Database
    API --> Storage
    Storage <--> ObjectStore
```

---

## 🚀 Platforms & Applications

| Platform | Path | Tech Stack | Highlights |
| :--- | :--- | :--- | :--- |
| **Web** | [`apps/web`](./apps/web/README.md) | **Next.js 16**, React 19, Tailwind CSS v4 | App Router, responsive discovery & search, shared `@repo/ui` details, watchlist & session management |
| **Mobile** | [`apps/mobile`](./apps/mobile/README.md) | **Expo SDK 58**, React Native 0.88, NativeWind v4, Expo Router | Cross-platform (iOS/Android), series ratings graph, watch providers, voice search, TV QR scanner |
| **Desktop** | [`apps/desktop`](./apps/desktop/README.md) | **Electron 30**, Vite 5, React 18, Tailwind CSS v4 | Native desktop client, shared `@repo/ui` movie & TV details, deep-link & loopback OAuth |
| **API** | [`apps/api`](./apps/api/README.md) | **Express 5**, TypeScript, PostgreSQL, S3 Storage, TMDb API | RESTful backend, Passport Google OAuth2, JWT sessions, rate limiting, Winston logging |

---

## 📦 Shared Packages

Kino Plus maintains modularity and high code reuse through internal packages:

- **[`@repo/ui`](./packages/ui)**: Reusable cross-platform UI components shared across Web and Desktop (`MediaDetailsView`, `MediaCard`, `MediaSlider`, `TrailerCard`, `TrailerSlider`, `SeasonTabsList`, `SeriesRatingsGraph`, `WatchProviders`, `WatchlistGrid`, `AuthPage`, `GoogleSignInButton`, `KinoLogo`).
- **[`@repo/eslint-config`](./packages/eslint-config)**: Shared ESLint flat configurations for Next.js, React, and base TypeScript packages.
- **[`@repo/typescript-config`](./packages/typescript-config)**: Shared `tsconfig.json` configurations across the workspace.

---

## 📁 Repository Structure

```
kino-plus/
├── .github/
│   ├── ISSUE_TEMPLATE/        # Bug report and feature request templates
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── workflows/ci.yml       # GitHub Actions CI workflow
├── .vscode/                   # Recommended extensions and workspace settings
├── apps/
│   ├── api/                   # Express 5 backend API & TMDb integration
│   ├── desktop/               # Electron + Vite + React desktop application
│   ├── mobile/                # Expo SDK 58 React Native application
│   └── web/                   # Next.js 16 App Router web application
├── packages/
│   ├── eslint-config/         # Reusable ESLint configs
│   ├── typescript-config/     # Reusable TypeScript compiler configs
│   └── ui/                    # Shared design system & UI components
├── scripts/                   # Workspace setup & Windows build helpers
├── .gitignore
├── .npmrc
├── .prettierignore
├── .prettierrc
├── CODE_OF_CONDUCT.md         # Contributor Covenant Code of Conduct
├── CONTRIBUTING.md            # Contribution guidelines & workflow
├── package.json               # Root monorepo workspace configuration
├── pnpm-lock.yaml             # Frozen dependency lockfile
├── pnpm-workspace.yaml        # pnpm monorepo workspace definition
├── README.md                  # Project documentation
└── turbo.json                 # Turborepo task pipeline configuration
```

---

## 🛠️ Getting Started

### Prerequisites

- **Node.js**: `v24.x` or higher
- **pnpm**: `v11.25.0` or higher (`corepack enable` or `npm install -g pnpm@11.25.0`)
- **Turborepo**: `v2.x` (`npm install -g turbo`)

### Installation

1. **Clone the repository:**
   ```bash
   git clone https://github.com/shakibcsw/kino-plus.git
   cd kino-plus
   ```

2. **Install all monorepo dependencies:**
   ```bash
   pnpm install
   ```

3. **Configure environment variables:**
   Copy the example environment file for the backend API:
   ```bash
   cp apps/api/.env.example apps/api/.env
   ```
   Fill in your PostgreSQL database credentials, TMDb API key, AWS S3/Cloudflare R2 storage credentials, and Google OAuth credentials.

---

## 💻 Development & Available Scripts

Run common tasks from the root directory:

```bash
# Start all applications in development mode simultaneously
pnpm run dev

# Target a specific application with Turbo filter:
pnpm turbo run dev --filter=web       # Start Web application
pnpm turbo run dev --filter=desktop   # Start Desktop application
pnpm turbo run dev --filter=mobile    # Start Mobile application
pnpm turbo run dev --filter=api       # Start Backend API service

# Build all applications and packages
pnpm run build

# Run lint checks across the entire monorepo
pnpm run lint

# Run TypeScript static type checking
pnpm run check-types

# Format all files with Prettier
pnpm run format
```

---

## 🤝 Contributing

We welcome contributions from the community! Please check out our [Contributing Guide](./CONTRIBUTING.md) to get started.

Please ensure all participants adhere to our [Code of Conduct](./CODE_OF_CONDUCT.md).

---

## 📬 Contact

Have questions, suggestions, or want to collaborate? Feel free to reach out:

- **Email**: [shakibcsw@gmail.com](mailto:shakibcsw@gmail.com)
- **GitHub**: [@shakibcsw](https://github.com/shakibcsw)
- **Repository**: [https://github.com/shakibcsw/kino-plus](https://github.com/shakibcsw/kino-plus)

---

## 📄 License

This project is licensed under the [MIT License](./LICENSE).

