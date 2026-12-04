import { MovieMedia, MusicTrack, WatchProvider } from '../types/soundscene';

export type MusicPlaybackCapability =
  | 'DIRECT_PREVIEW'
  | 'EXTERNAL_STREAM_ONLY'
  | 'UNAVAILABLE';

export interface MusicListenSource {
  provider: string;
  url: string;
  kind: 'PREVIEW' | 'STREAM';
}

export interface MusicContentDiscovery {
  title: string;
  artist: string;
  previewUrl?: string;
  capability: MusicPlaybackCapability;
  sources: MusicListenSource[];
  availabilityNote: string;
}

export type MovieWatchCapability =
  | 'STREAMING_OR_RENT_AVAILABLE'
  | 'TRAILER_ONLY'
  | 'UNAVAILABLE';

export interface MovieContentDiscovery {
  tmdbId: number;
  title: string;
  region: string;
  capability: MovieWatchCapability;
  providers: WatchProvider[];
  watchPageUrl?: string;
  trailerUrl?: string;
  availabilityNote: string;
  attribution: string;
  isSampleData: boolean;
}

function sanitizeHttpsUrl(raw?: string): string | undefined {
  if (!raw?.trim()) return undefined;
  const trimmed = raw.trim();
  return trimmed.startsWith('https://') ? trimmed : undefined;
}

export function discoverMusicContent(
  track: MusicTrack,
  isOnline: boolean
): MusicContentDiscovery {
  if (!isOnline) {
    return {
      title: track.title,
      artist: track.artist,
      capability: 'UNAVAILABLE',
      sources: [],
      availabilityNote:
        'You are offline. Reconnect to check supported playback and streaming sources.',
    };
  }

  const previewUrl = sanitizeHttpsUrl(track.previewUrl);
  const sources: MusicListenSource[] = [];

  if (previewUrl) {
    sources.push({
      provider: '30s Audio Preview',
      url: previewUrl,
      kind: 'PREVIEW',
    });
  }

  for (const link of track.externalLinks) {
    const safeUrl = sanitizeHttpsUrl(link.url);
    if (safeUrl && !sources.some((s) => s.url === safeUrl)) {
      sources.push({
        provider: link.provider,
        url: safeUrl,
        kind: 'STREAM',
      });
    }
  }

  const streamSources = sources.filter((s) => s.kind === 'STREAM');

  if (previewUrl) {
    return {
      title: track.title,
      artist: track.artist,
      previewUrl,
      capability: 'DIRECT_PREVIEW',
      sources,
      availabilityNote:
        'Verified audio preview is ready to play, plus supported streaming sources below.',
    };
  }

  if (streamSources.length > 0) {
    return {
      title: track.title,
      artist: track.artist,
      capability: 'EXTERNAL_STREAM_ONLY',
      sources,
      availabilityNote:
        'Direct playback is unavailable in preview. Open a supported music platform below to listen.',
    };
  }

  return {
    title: track.title,
    artist: track.artist,
    capability: 'UNAVAILABLE',
    sources: [],
    availabilityNote:
      'No playable audio preview or supported streaming source was found for this song.',
  };
}

export function discoverMovieContent(
  movie: MovieMedia,
  isOnline: boolean
): MovieContentDiscovery {
  if (!isOnline) {
    return {
      tmdbId: movie.tmdbId,
      title: movie.title,
      region: 'US',
      capability: 'UNAVAILABLE',
      providers: [],
      availabilityNote:
        'You are offline. Connect to the internet to check verified streaming and watch sources.',
      attribution: 'Watch data powered by TMDB & JustWatch',
      isSampleData: movie.isSampleData,
    };
  }

  const providers = movie.watchAvailability?.providers ?? [];
  const watchPageUrl = sanitizeHttpsUrl(movie.watchAvailability?.watchPageUrl);
  const trailerUrl = sanitizeHttpsUrl(movie.trailerUrl);
  const region = movie.watchAvailability?.region ?? 'US';

  if (providers.length > 0) {
    return {
      tmdbId: movie.tmdbId,
      title: movie.title,
      region,
      capability: 'STREAMING_OR_RENT_AVAILABLE',
      providers,
      watchPageUrl,
      trailerUrl,
      availabilityNote: movie.isSampleData
        ? `Sample watch availability preview (${region}). On Android, live regional providers load from TMDB.`
        : `Watch sources verified via TMDB for region ${region}.`,
      attribution: 'Watch data powered by TMDB & JustWatch',
      isSampleData: movie.isSampleData,
    };
  }

  if (trailerUrl || watchPageUrl) {
    return {
      tmdbId: movie.tmdbId,
      title: movie.title,
      region,
      capability: 'TRAILER_ONLY',
      providers: [],
      watchPageUrl,
      trailerUrl,
      availabilityNote: trailerUrl
        ? `No streaming providers are listed for ${region}. Official trailer is available.`
        : 'Open TMDB Watch Options to check regional streaming availability.',
      attribution: 'Watch data powered by TMDB & JustWatch',
      isSampleData: movie.isSampleData,
    };
  }

  return {
    tmdbId: movie.tmdbId,
    title: movie.title,
    region,
    capability: 'UNAVAILABLE',
    providers: [],
    availabilityNote:
      'No verified streaming, rental, or trailer watch source was found for this title.',
    attribution: 'Watch data powered by TMDB & JustWatch',
    isSampleData: movie.isSampleData,
  };
}
