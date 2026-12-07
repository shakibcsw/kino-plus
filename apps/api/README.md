# Kino Plus API (`apps/api`)

Backend REST API service for **Kino Plus**, powering authentication, device session tracking, TMDb media discovery, watch provider lookup, user watchlists, search history, and S3-compatible object storage across the Web, Mobile, and Desktop clients.

---

## Tech Stack

- **Runtime & Framework**: Node.js (`>=24`), Express 5, TypeScript 5
- **Database**: PostgreSQL (`pg`)
- **Authentication**: Passport.js (`passport-google-oauth20`), JWT access & refresh tokens (`jsonwebtoken`), `express-session`
- **External Integrations**: TMDb API (movies, TV shows, anime, episode ratings, watch providers), S3-compatible storage
- **Security & Observability**: `express-rate-limit`, `cors`, `compression`, `winston`, `morgan`

---

## Getting Started

### 1. Configure Environment Variables

Copy `.env.example` to `.env` inside `apps/api/`:

```bash
cp apps/api/.env.example apps/api/.env
```

Required and optional environment variables:

| Variable | Description | Example |
| :--- | :--- | :--- |
| `PORT` | HTTP server port | `5000` |
| `NODE_ENV` | Environment mode (`development` \| `production`) | `development` |
| `CLIENT_URL` | Primary web client origin for CORS and redirects | `http://localhost:3000` |
| `MOVIE_DB_API_KEY` | TMDb API key | `your_tmdb_api_key` |
| `SESSION_SECRET` | Express session signing secret | `your_session_secret` |
| `JWT_SECRET` | JWT signing secret | `your_jwt_secret` |
| `GOOGLE_CLIENT_ID` | Google OAuth 2.0 client ID | `your_google_client_id` |
| `GOOGLE_CLIENT_SECRET` | Google OAuth 2.0 client secret | `your_google_client_secret` |
| `GOOGLE_CALLBACK_URL` | Google OAuth callback URL | `http://localhost:5000/auth/google/callback` |
| `DATABASE_URL` | PostgreSQL connection string | `postgresql://user:password@host/database?sslmode=require` |
| `AWS_ENDPOINT_URL_S3` | S3-compatible storage endpoint | `https://your-s3-endpoint` |
| `AWS_ACCESS_KEY_ID` | S3 access key ID | `your_aws_access_key_id` |
| `AWS_SECRET_ACCESS_KEY` | S3 secret access key | `your_aws_secret_access_key` |
| `AWS_REGION` | S3 region | `ap-southeast-1` |
| `AWS_BUCKET_NAME` | S3 bucket name | `kino-plus` |

### 2. Run Locally

From the repository root:

```bash
# Start API in watch mode
pnpm turbo run dev --filter=api

# Type-check & build
pnpm --filter api check-types
pnpm --filter api build
```

Or from `apps/api`:

```bash
pnpm dev
pnpm build
pnpm start
```

---

## Project Structure

```text
apps/api/src/
├── app.ts                    # Express app configuration & middleware stack
├── index.ts                  # Server bootstrap & graceful shutdown
├── config/                   # Database, environment validation, Passport setup
├── controllers/              # Route request handlers
├── db/queries/               # PostgreSQL query modules (auth, sessions, user data)
├── logger/                   # Morgan HTTP logger & Winston application logger
├── middlewares/              # Auth guards, error handler, rate limiter
├── routes/                   # Express route definitions
├── services/                 # Auth, user data, S3 storage, and TMDb services
├── types/                    # Shared backend TypeScript definitions
└── utils/                    # ApiError, ApiResponse, asyncHandler, auth cache
```

---

## API Routes Overview

| Base Path | Auth Required | Purpose |
| :--- | :--- | :--- |
| `/health` | No | Service health check |
| `/country` | No | Client country/region detection |
| `/auth` | Mixed | Google OAuth (`web`, `desktop`, `mobile`), JWT refresh, logout, `/me`, and active session management (`/sessions`) |
| `/config` | Yes | Authenticated client route and endpoint configuration |
| `/movies` | Yes | Trending, popular, top-rated, anime, categories, search, movie/TV details, season episodes, series episode ratings graph, logos, and watch providers |
| `/user` | Yes | Watchlist, continue watching, search history, and account deletion |
| `/storage` | Mixed | Storage health (`/status`, public) and presigned uploads, uploads, and deletion (protected) |
