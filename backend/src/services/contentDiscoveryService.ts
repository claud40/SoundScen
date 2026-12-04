import { searchPublicMusicCatalog } from "./musicService.js";
import {
  getTmdbMovieDetails,
  getTmdbTvDetails,
  WatchProviderItem,
} from "./tmdbService.js";

export type MusicPlaybackCapability =
  | "DIRECT_PREVIEW"
  | "EXTERNAL_STREAM_ONLY"
  | "UNAVAILABLE";

export interface MusicContentDiscoveryResult {
  title: string;
  artist: string;
  album: string | null;
  artwork_url: string | null;
  release_date: string | null;
  genre: string | null;
  preview_url: string | null;
  playback_capability: MusicPlaybackCapability;
  sources: Array<{ provider: string; url: string; kind: "PREVIEW" | "STREAM" }>;
  availability_note: string;
}

export type MovieWatchCapability =
  | "STREAMING_OR_RENT_AVAILABLE"
  | "TRAILER_ONLY"
  | "UNAVAILABLE";

export interface MovieContentDiscoveryResult {
  tmdb_id: number;
  media_category: "MOVIE" | "TV";
  title: string;
  region: string;
  watch_capability: MovieWatchCapability;
  watch_page_url: string | null;
  trailer_url: string | null;
  providers: WatchProviderItem[];
  availability_note: string;
  attribution: string;
}

function normalizeText(value: string): string {
  return value.toLowerCase().replace(/[^a-z0-9\s]/g, " ").replace(/\s+/g, " ").trim();
}

export async function discoverMusicSources(params: {
  title: string;
  artist: string;
  album?: string;
}): Promise<MusicContentDiscoveryResult> {
  const query = `${params.title} ${params.artist}`.trim();
  const candidates = await searchPublicMusicCatalog(query);

  const normTitle = normalizeText(params.title);
  const normArtist = normalizeText(params.artist);

  const matched =
    candidates.find((item) => {
      const itemTitle = normalizeText(item.title);
      const itemArtist = normalizeText(item.artist);
      return (
        (itemTitle.includes(normTitle) || normTitle.includes(itemTitle)) &&
        (normArtist.length === 0 ||
          itemArtist.includes(normArtist) ||
          normArtist.includes(itemArtist))
      );
    }) || null;

  const previewUrl = matched?.preview_url ?? null;
  const sources: Array<{ provider: string; url: string; kind: "PREVIEW" | "STREAM" }> = [];

  if (previewUrl) {
    sources.push({
      provider: "30s Audio Preview",
      url: previewUrl,
      kind: "PREVIEW",
    });
  }

  for (const link of matched?.external_links ?? []) {
    if (!sources.some((s) => s.url === link.url)) {
      sources.push({
        provider: link.provider,
        url: link.url,
        kind: "STREAM",
      });
    }
  }

  let playbackCapability: MusicPlaybackCapability = "UNAVAILABLE";
  let availabilityNote =
    "No playable audio preview or verified streaming source was found for this song.";

  if (previewUrl) {
    playbackCapability = "DIRECT_PREVIEW";
    availabilityNote =
      "Verified 30-second audio preview is ready to play, plus supported streaming destinations.";
  } else if (sources.length > 0) {
    playbackCapability = "EXTERNAL_STREAM_ONLY";
    availabilityNote =
      "Direct in-app playback is unavailable. Use a supported streaming platform below to listen.";
  }

  return {
    title: matched?.title || params.title,
    artist: matched?.artist || params.artist,
    album: matched?.album || params.album || null,
    artwork_url: matched?.artwork_url || null,
    release_date: matched?.release_date || null,
    genre: matched?.genre || null,
    preview_url: previewUrl,
    playback_capability: playbackCapability,
    sources,
    availability_note: availabilityNote,
  };
}

export async function discoverMovieSources(params: {
  tmdbId: number;
  mediaCategory: "MOVIE" | "TV";
  region?: string;
}): Promise<MovieContentDiscoveryResult> {
  const details =
    params.mediaCategory === "TV"
      ? await getTmdbTvDetails(params.tmdbId, params.region || "US")
      : await getTmdbMovieDetails(params.tmdbId, params.region || "US");

  const availability = details.watch_availability;
  const providers = availability?.providers ?? [];
  const watchPageUrl = availability?.watch_page_url ?? null;
  const trailerUrl = details.trailer_url ?? null;

  let watchCapability: MovieWatchCapability = "UNAVAILABLE";
  let availabilityNote =
    "No verified streaming, rental, or trailer watch source was found for this title.";

  if (providers.length > 0) {
    watchCapability = "STREAMING_OR_RENT_AVAILABLE";
    availabilityNote = `Watch options verified via TMDB for region ${availability?.region || "US"}.`;
  } else if (trailerUrl || watchPageUrl) {
    watchCapability = "TRAILER_ONLY";
    availabilityNote = trailerUrl
      ? "No streaming providers are listed for this region. Official trailer is available."
      : "Open the TMDB watch page to check regional streaming availability.";
  }

  return {
    tmdb_id: details.tmdb_id,
    media_category: details.media_category,
    title: details.title,
    region: availability?.region || "US",
    watch_capability: watchCapability,
    watch_page_url: watchPageUrl,
    trailer_url: trailerUrl,
    providers,
    availability_note: availabilityNote,
    attribution: "Watch data powered by TMDB & JustWatch",
  };
}
