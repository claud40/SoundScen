import crypto from "node:crypto";
import { MusicTrackDto, searchPublicMusicCatalog } from "../musicService.js";
import {
  extensionForMimeType,
  MusicRecognitionProvider,
  MusicRecognitionResult,
} from "./types.js";

interface AcrMusicEntry {
  acrid?: string;
  title?: string;
  artists?: Array<{ name?: string }>;
  album?: { name?: string };
  release_date?: string;
  genres?: Array<{ name?: string }>;
  external_ids?: { isrc?: string };
  external_metadata?: {
    spotify?: { track?: { id?: string } };
    deezer?: { track?: { id?: string } };
    youtube?: { vid?: string };
  };
  score?: number;
}

interface AcrCloudResponse {
  status?: {
    code?: number;
    msg?: string;
  };
  metadata?: {
    music?: AcrMusicEntry[];
  };
}

const VALID_HOSTNAME_REGEX = /^[a-zA-Z0-9.-]+$/;

export class AcrCloudRecognitionProvider implements MusicRecognitionProvider {
  readonly id = "acrcloud";
  readonly displayName = "ACRCloud Audio Fingerprinting";

  private getConfig(): { host: string; accessKey: string; accessSecret: string } | null {
    const rawHost = process.env.ACRCLOUD_HOST?.trim();
    const accessKey = process.env.ACRCLOUD_ACCESS_KEY?.trim();
    const accessSecret = process.env.ACRCLOUD_ACCESS_SECRET?.trim();
    if (!rawHost || !accessKey || !accessSecret) return null;

    const cleanHost = rawHost.replace(/^https?:\/\//i, "").replace(/\/.*$/, "");
    if (!VALID_HOSTNAME_REGEX.test(cleanHost)) {
      throw new Error("Invalid ACRCLOUD_HOST hostname format.");
    }
    return { host: cleanHost, accessKey, accessSecret };
  }

  isConfigured(): boolean {
    const rawHost = process.env.ACRCLOUD_HOST?.trim();
    const accessKey = process.env.ACRCLOUD_ACCESS_KEY?.trim();
    const accessSecret = process.env.ACRCLOUD_ACCESS_SECRET?.trim();
    return Boolean(rawHost && accessKey && accessSecret);
  }

  async recognize(audioBuffer: Buffer, mimeType: string): Promise<MusicRecognitionResult> {
    const cfg = this.getConfig();
    if (!cfg) {
      throw new Error("ACRCloud credentials are not configured.");
    }

    const httpMethod = "POST";
    const httpUri = "/v1/identify";
    const dataType = "audio";
    const signatureVersion = "1";
    const timestamp = Math.floor(Date.now() / 1000).toString();

    const stringToSign = [
      httpMethod,
      httpUri,
      cfg.accessKey,
      dataType,
      signatureVersion,
      timestamp,
    ].join("\n");

    const signature = crypto
      .createHmac("sha1", cfg.accessSecret)
      .update(stringToSign)
      .digest("base64");

    const ext = extensionForMimeType(mimeType);
    const form = new FormData();
    form.append("sample", new Blob([new Uint8Array(audioBuffer)], { type: mimeType }), `sample.${ext}`);
    form.append("access_key", cfg.accessKey);
    form.append("data_type", dataType);
    form.append("signature_version", signatureVersion);
    form.append("signature", signature);
    form.append("sample_bytes", String(audioBuffer.length));
    form.append("timestamp", timestamp);

    const response = await fetch(`https://${cfg.host}/v1/identify`, {
      method: "POST",
      body: form,
      signal: AbortSignal.timeout(15_000),
    });

    if (!response.ok) {
      throw new Error(`ACRCloud recognition failed with HTTP ${response.status}`);
    }

    const payload = (await response.json()) as AcrCloudResponse;
    const code = payload.status?.code ?? -1;

    if (code === 1001) {
      return {
        status: "not_found",
        configured: true,
        provider: this.id,
        confidence: "INCONCLUSIVE",
        track: null,
        message: "Song Not Found. Try holding your device closer to the audio source.",
      };
    }

    if (code !== 0) {
      throw new Error(payload.status?.msg || `ACRCloud returned status code ${code}`);
    }

    const match = payload.metadata?.music?.[0];
    if (!match || !match.title) {
      return {
        status: "not_found",
        configured: true,
        provider: this.id,
        confidence: "INCONCLUSIVE",
        track: null,
        message: "Song Not Found. No clear match was returned for this audio sample.",
      };
    }

    const artist =
      match.artists?.map((a) => a.name).filter(Boolean).join(", ") || "Unknown Artist";

    const externalLinks: Array<{ provider: string; url: string }> = [];
    const spotifyTrackId = match.external_metadata?.spotify?.track?.id;
    if (spotifyTrackId) {
      externalLinks.push({
        provider: "Spotify",
        url: `https://open.spotify.com/track/${encodeURIComponent(spotifyTrackId)}`,
      });
    }
    const deezerTrackId = match.external_metadata?.deezer?.track?.id;
    if (deezerTrackId) {
      externalLinks.push({
        provider: "Deezer",
        url: `https://www.deezer.com/track/${encodeURIComponent(deezerTrackId)}`,
      });
    }
    const youtubeVid = match.external_metadata?.youtube?.vid;
    if (youtubeVid) {
      externalLinks.push({
        provider: "YouTube Music",
        url: `https://music.youtube.com/watch?v=${encodeURIComponent(youtubeVid)}`,
      });
    }

    // Best-effort artwork, audio preview & Apple Music link enrichment once ACRCloud confirmed the song
    let artworkUrl: string | null = null;
    let previewUrl: string | null = null;
    try {
      const catalogHits = await searchPublicMusicCatalog(`${match.title} ${artist}`);
      const best = catalogHits[0];
      if (best) {
        artworkUrl = best.artwork_url ?? null;
        previewUrl = best.preview_url ?? null;
        for (const link of best.external_links) {
          if (!externalLinks.some((existing) => existing.provider === link.provider)) {
            externalLinks.push(link);
          }
        }
      }
    } catch {
      // Metadata enrichment failure must not fail a real audio fingerprint match
    }

    const score = match.score ?? 80;
    const confidence = score >= 75 ? "CONFIRMED" : "PROBABLE";
    const track: MusicTrackDto = {
      id: match.acrid || match.external_ids?.isrc || `acr_${Date.now()}`,
      title: match.title,
      artist,
      album: match.album?.name || null,
      artwork_url: artworkUrl,
      preview_url: previewUrl,
      release_date: match.release_date || null,
      genre: match.genres?.[0]?.name || null,
      external_links: externalLinks,
      isrc: match.external_ids?.isrc || null,
    };

    return {
      status: "matched",
      configured: true,
      provider: this.id,
      confidence,
      track,
      message: null,
    };
  }
}
