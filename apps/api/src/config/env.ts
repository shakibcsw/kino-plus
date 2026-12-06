import dotenv from 'dotenv';
import path from 'path';
import fs from 'fs';

// Look for .env in current working dir, apps/api/.env, or parent directories
const potentialEnvPaths = [
  path.resolve(process.cwd(), '.env'),
  path.resolve(process.cwd(), 'apps/api/.env'),
  path.resolve(__dirname, '../../.env'),
  path.resolve(__dirname, '../.env'),
  path.resolve(__dirname, '.env'),
];

for (const envPath of potentialEnvPaths) {
  if (fs.existsSync(envPath)) {
    dotenv.config({ path: envPath });
  }
}

// ─── Validate required secrets at startup ────────────────────────────────────
const MISSING: string[] = [];
if (!process.env.MOVIE_DB_API_KEY) MISSING.push('MOVIE_DB_API_KEY');
if (!process.env.SESSION_SECRET)   MISSING.push('SESSION_SECRET');
if (!process.env.JWT_SECRET)       MISSING.push('JWT_SECRET');
if (MISSING.length > 0) {
  console.warn(
    `[ENV] ⚠️  Missing required environment variables: ${MISSING.join(', ')}.\n` +
    `       Copy apps/api/.env.example → apps/api/.env and fill in the values.`
  );
}

export const ENV = {
  PORT: parseInt(process.env.PORT || '5000', 10),
  NODE_ENV: process.env.NODE_ENV || 'development',
  CLIENT_URL: process.env.CLIENT_URL || 'http://localhost:3000',
  MOVIE_DB_API_KEY: process.env.MOVIE_DB_API_KEY || '',
  SESSION_SECRET: process.env.SESSION_SECRET || '',
  JWT_SECRET: process.env.JWT_SECRET || '',
  GOOGLE: {
    CLIENT_ID: process.env.GOOGLE_CLIENT_ID || '',
    CLIENT_SECRET: process.env.GOOGLE_CLIENT_SECRET || '',
    CALLBACK_URL:
      process.env.GOOGLE_CALLBACK_URL || 'http://localhost:5000/auth/google/callback',
  },
  DATABASE: {
    URL: process.env.DATABASE_URL || '',
  },
  STORAGE: {
    ENDPOINT: process.env.AWS_ENDPOINT_URL_S3 || '',
    ACCESS_KEY_ID: process.env.AWS_ACCESS_KEY_ID || '',
    SECRET_ACCESS_KEY: process.env.AWS_SECRET_ACCESS_KEY || '',
    REGION: process.env.AWS_REGION || 'ap-southeast-1',
    BUCKET: process.env.AWS_BUCKET_NAME || 'kino-plus',
  },
};

export const {
  PORT,
  NODE_ENV,
  CLIENT_URL,
  MOVIE_DB_API_KEY,
  SESSION_SECRET,
  JWT_SECRET,
  GOOGLE,
  DATABASE,
  STORAGE,
} = ENV;
