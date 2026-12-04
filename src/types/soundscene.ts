export type PreviewRoute =
  | 'onboarding'
  | 'home'
  | 'music'
  | 'movies'
  | 'music-result'
  | 'movie-result'
  | 'movie-details'
  | 'discoveries'
  | 'favourites'
  | 'search'
  | 'profile'
  | 'settings';

export type MediaCategory = 'MUSIC' | 'MOVIE' | 'TV';

export type RecognitionConfidence =
  | 'CONFIRMED'
  | 'PROBABLE'
  | 'AI_ASSISTED_POSSIBLE'
  | 'INCONCLUSIVE';

export type RecognitionMethod =
  | 'AUDIO_FINGERPRINT'
  | 'MOVIE_AUDIO'
  | 'MOVIE_VISUAL'
  | 'MANUAL_SEARCH';

export type ThemeMode = 'DARK' | 'LIGHT' | 'SYSTEM';

export type MusicScanPhase =
  | 'idle'
  | 'listening'
  | 'matching'
  | 'no-match'
  | 'config-required'
  | 'error'
  | 'permission-denied';

export type MovieScanPhase =
  | 'hub'
  | 'camera'
  | 'recording-audio'
  | 'analyzing'
  | 'error';

export interface MusicTrack {
  id: string;
  title: string;
  artist: string;
  album?: string;
  artworkUrl?: string;
  previewUrl?: string;
  paletteSeed: [string, string];
  releaseDate?: string;
  genre?: string;
  lyricsNote: string;
  externalLinks: Array<{ provider: string; url: string }>;
  isrc?: string;
  confidence: RecognitionConfidence;
  recognisedAtMillis: number;
  isSampleData: boolean;
}

export type WatchAccessType = 'STREAM' | 'FREE' | 'RENT' | 'BUY';

export interface WatchProvider {
  providerId: number;
  providerName: string;
  accessType: WatchAccessType;
}

export interface MovieWatchAvailability {
  region: string;
  watchPageUrl?: string;
  providers: WatchProvider[];
}

export interface CastMember {
  id: number;
  name: string;
  character: string;
}

export interface MovieMedia {
  tmdbId: number;
  mediaCategory: 'MOVIE' | 'TV';
  title: string;
  releaseYear: string;
  genres: string[];
  overview: string;
  posterUrl?: string;
  paletteSeed: [string, string];
  voteAverage: number;
  runtimeMinutes?: number;
  numberOfSeasons?: number;
  director: string;
  cast: CastMember[];
  trailerUrl?: string;
  watchAvailability?: MovieWatchAvailability;
  isSampleData: boolean;
}

export interface MovieCandidate {
  media: MovieMedia;
  confidence: RecognitionConfidence;
  matchReason: string;
}

export interface MovieRecognitionResult {
  method: RecognitionMethod;
  overallConfidence: RecognitionConfidence;
  summaryNote: string;
  transcript?: string;
  detectedClues: string[];
  candidates: MovieCandidate[];
  recognisedAtMillis: number;
  isSampleData: boolean;
}

export interface DiscoveryRecord {
  id: string;
  mediaCategory: MediaCategory;
  recognitionMethod: RecognitionMethod;
  confidence: RecognitionConfidence;
  title: string;
  subtitle: string;
  artworkUrl?: string;
  paletteSeed: [string, string];
  externalId: string;
  releaseYear?: string;
  recognisedAtMillis: number;
  isSampleData: boolean;
}

export interface FavouriteItem {
  id: string;
  mediaCategory: MediaCategory;
  title: string;
  subtitle: string;
  artworkUrl?: string;
  paletteSeed: [string, string];
  externalId: string;
  releaseYear?: string;
  addedAtMillis: number;
}

export interface UserProfile {
  displayName: string;
  email: string | null;
  isGuest: boolean;
  isEmailVerified: boolean;
  cloudSyncEnabled: boolean;
}

export interface UserSettings {
  themeMode: ThemeMode;
  notificationsEnabled: boolean;
  micGranted: boolean;
  cameraGranted: boolean;
}
