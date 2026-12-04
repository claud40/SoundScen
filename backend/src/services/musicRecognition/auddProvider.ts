import { MusicTrackDto } from "../musicService.js";
import {
  extensionForMimeType,
  MusicRecognitionProvider,
  MusicRecognitionResult,
  sanitizeHttpsUrl,
} from "./types.js";

interface AuddAppleMusicPayload {
  url?: string;
  isrc?: string;
  genreNames?: string[];
  artwork?: { url?: string };
  previews?: Array<{ url?: string }>;
}

interface AuddSpotifyPayload {
  external_urls?: { spotify?: string };
  external_ids?: { isrc?: string };
  preview_url?: string;
  album?: {
    images?: Array<{ url?: string }>;
  };
}

interface AuddDeezerPayload {
  link?: string;
  preview?: string;
  album?: { cover_big?: string; cover_medium?: string };
}

interface AuddTrackResult {
  artist?: string;
  title?: string;
  album?: string;
  release_date?: string;
  song_link?: string;
  apple_music?: AuddAppleMusicPayload;
  spotify?: AuddSpotifyPayload;
  deezer?: AuddDeezerPayload;
}

interface AuddApiResponse {
  status?: string;
  result?: AuddTrackResult | null;
  error?: {
    error_code?: number;
    error_message?: string;
  };
}

export class AuddRecognitionProvider implements MusicRecognitionProvider {
  readonly id = "audd";
  readonly displayName = "AudD Audio Fingerprinting";

  private get apiToken(): string | undefined {
    const token = process.env.AUDD_API_TOKEN?.trim();
    return token ? token : undefined;
  }

  isConfigured(): boolean {
    return Boolean(this.apiToken);
  }

  async recognize(audioBuffer: Buffer, mimeType: string): Promise<MusicRecognitionResult> {
    const token = this.apiToken;
    if (!token) {
      throw new Error("AUDD_API_TOKEN is not configured.");
    }

    const form = new FormData();
    form.append("api_token", token);
    form.append("return", "apple_music,spotify,deezer");

    const ext = extensionForMimeType(mimeType);
    const audioBlob = new Blob([new Uint8Array(audioBuffer)], { type: mimeType });
    form.append("audio", audioBlob, `sample.${ext}`);

    const response = await fetch("https://api.audd.io/", {
      method: "POST",
      body: form,
      signal: AbortSignal.timeout(15_000),
    });

    if (!response.ok) {
      throw new Error(`AudD recognition failed with HTTP ${response.status}`);
    }

    const payload = (await response.json()) as AuddApiResponse;
    if (payload.status === "error") {
      throw new Error(payload.error?.error_message || "AudD recognition returned an error.");
    }

    const matched = payload.result;
    if (!matched || !matched.title || !matched.artist) {
      return {
        status: "not_found",
        configured: true,
        provider: this.id,
        confidence: "INCONCLUSIVE",
        track: null,
        message: "Song Not Found. Try holding your device closer to the audio source.",
      };
    }

    const appleArtworkRaw = matched.apple_music?.artwork?.url
      ?.replace("{w}", "600")
      .replace("{h}", "600");
    const artworkUrl =
      sanitizeHttpsUrl(appleArtworkRaw) ||
      sanitizeHttpsUrl(matched.spotify?.album?.images?.[0]?.url) ||
      sanitizeHttpsUrl(matched.deezer?.album?.cover_big) ||
      sanitizeHttpsUrl(matched.deezer?.album?.cover_medium);

    const externalLinks: Array<{ provider: string; url: string }> = [];
    const spotifyUrl = sanitizeHttpsUrl(matched.spotify?.external_urls?.spotify);
    if (spotifyUrl) {
      externalLinks.push({ provider: "Spotify", url: spotifyUrl });
    }
    const appleMusicUrl = sanitizeHttpsUrl(matched.apple_music?.url);
    if (appleMusicUrl) {
      externalLinks.push({ provider: "Apple Music", url: appleMusicUrl });
    }
    const deezerUrl = sanitizeHttpsUrl(matched.deezer?.link);
    if (deezerUrl) {
      externalLinks.push({ provider: "Deezer", url: deezerUrl });
    }
    const fallbackLink = sanitizeHttpsUrl(matched.song_link);
    if (externalLinks.length === 0 && fallbackLink) {
      externalLinks.push({ provider: "Listen Link", url: fallbackLink });
    }

    const isrc =
      matched.apple_music?.isrc || matched.spotify?.external_ids?.isrc || null;
    const stableId =
      isrc ||
      `audd_${Buffer.from(`${matched.artist}:${matched.title}`).toString("base64url").slice(0, 24)}`;

    const previewUrl =
      sanitizeHttpsUrl(matched.apple_music?.previews?.[0]?.url) ||
      sanitizeHttpsUrl(matched.deezer?.preview) ||
      sanitizeHttpsUrl(matched.spotify?.preview_url);

    const track: MusicTrackDto = {
      id: stableId,
      title: matched.title,
      artist: matched.artist,
      album: matched.album || null,
      artwork_url: artworkUrl,
      preview_url: previewUrl,
      release_date: matched.release_date || null,
      genre: matched.apple_music?.genreNames?.[0] || null,
      external_links: externalLinks,
      isrc,
    };

    return {
      status: "matched",
      configured: true,
      provider: this.id,
      confidence: "CONFIRMED",
      track,
      message: null,
    };
  }
}
