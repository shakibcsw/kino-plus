import { getApiBaseUrl } from './api';

/**
 * Google OAuth and Backend API Configuration constants for Kino+ Mobile
 *
 * Client IDs configured for Google Cloud Project 425815966389:
 * - Web Client ID (backend / offline access / token verification):
 *   425815966389-vvhqqn1q08r5etjub35ao0hp6ac3nr5c.apps.googleusercontent.com
 * - Android Client ID (Native Android package com.kino.mobile):
 *   425815966389-s6vr4m9s8r8dusnrfevrur2u3noingu5.apps.googleusercontent.com
 * - iOS Client ID (Native iOS bundle com.kino.mobile):
 *   425815966389-mv3ftmp643h6qk61mit8gfnapkdn866m.apps.googleusercontent.com
 */
export const GOOGLE_AUTH_CONFIG = {
  webClientId: '425815966389-vvhqqn1q08r5etjub35ao0hp6ac3nr5c.apps.googleusercontent.com',
  androidClientId: '425815966389-s6vr4m9s8r8dusnrfevrur2u3noingu5.apps.googleusercontent.com',
  iosClientId: '425815966389-mv3ftmp643h6qk61mit8gfnapkdn866m.apps.googleusercontent.com',
  iosUrlScheme: 'com.googleusercontent.apps.425815966389-mv3ftmp643h6qk61mit8gfnapkdn866m',
  scopes: ['profile', 'email'],
  offlineAccess: true,
} as const;

export const API_CONFIG = {
  get baseUrl() {
    return getApiBaseUrl();
  },
  endpoints: {
    mobileGoogleAuth: '/api/auth/mobile/google',
    logout: '/api/auth/logout',
  },
} as const;
