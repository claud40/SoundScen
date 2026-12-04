import { AcrCloudRecognitionProvider } from "./acrCloudProvider.js";
import { AuddRecognitionProvider } from "./auddProvider.js";
import { MusicRecognitionProvider, MusicRecognitionResult } from "./types.js";

const providers: MusicRecognitionProvider[] = [
  new AuddRecognitionProvider(),
  new AcrCloudRecognitionProvider(),
];

export function resolveActiveMusicProvider(): MusicRecognitionProvider | null {
  const preferred = process.env.MUSIC_RECOGNITION_PROVIDER?.trim().toLowerCase();
  if (preferred) {
    const match = providers.find((p) => p.id === preferred);
    if (match && match.isConfigured()) {
      return match;
    }
  }
  return providers.find((p) => p.isConfigured()) ?? null;
}

export function getMusicRecognitionStatus(): {
  configured: boolean;
  provider: string | null;
  supportedProviders: string[];
} {
  const active = resolveActiveMusicProvider();
  return {
    configured: Boolean(active),
    provider: active?.id ?? null,
    supportedProviders: providers.map((p) => p.id),
  };
}

export async function recognizeMusicAudio(
  audioBase64: string,
  mimeType: string
): Promise<MusicRecognitionResult> {
  const activeProvider = resolveActiveMusicProvider();
  if (!activeProvider) {
    return {
      status: "not_configured",
      configured: false,
      provider: null,
      confidence: "INCONCLUSIVE",
      track: null,
      message:
        "Music fingerprinting provider is not configured on the SoundScene backend. Set AUDD_API_TOKEN or ACRCLOUD_HOST, ACRCLOUD_ACCESS_KEY, and ACRCLOUD_ACCESS_SECRET in backend/.env.",
    };
  }

  const audioBuffer = Buffer.from(audioBase64, "base64");
  if (audioBuffer.length < 256 || audioBuffer.length > 6_000_000) {
    throw new Error("Audio sample payload size is out of bounds.");
  }

  return activeProvider.recognize(audioBuffer, mimeType);
}

export type { MusicRecognitionProvider, MusicRecognitionResult, MusicRecognitionStatus } from "./types.js";
