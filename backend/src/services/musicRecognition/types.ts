import { MusicTrackDto } from "../musicService.js";

export type MusicRecognitionStatus = "matched" | "not_found" | "not_configured";

export interface MusicRecognitionResult {
  status: MusicRecognitionStatus;
  configured: boolean;
  provider: string | null;
  confidence: "CONFIRMED" | "PROBABLE" | "INCONCLUSIVE";
  track: MusicTrackDto | null;
  message: string | null;
}

export interface MusicRecognitionProvider {
  readonly id: string;
  readonly displayName: string;
  isConfigured(): boolean;
  recognize(audioBuffer: Buffer, mimeType: string): Promise<MusicRecognitionResult>;
}

export function sanitizeHttpsUrl(raw: unknown): string | null {
  if (typeof raw !== "string" || !raw.trim()) return null;
  try {
    const parsed = new URL(raw.trim());
    return parsed.protocol === "https:" ? parsed.toString() : null;
  } catch {
    return null;
  }
}

export function extensionForMimeType(mimeType: string): string {
  switch (mimeType) {
    case "audio/mpeg":
      return "mp3";
    case "audio/mp4":
      return "m4a";
    case "audio/ogg":
      return "ogg";
    case "audio/wav":
    default:
      return "wav";
  }
}
