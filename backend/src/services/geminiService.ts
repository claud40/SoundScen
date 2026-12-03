import { GoogleGenAI, Type } from "@google/genai";
import { z } from "zod";

export interface VisualFrameInput {
  image_base64: string;
  mime_type: string;
}

export interface GeminiMovieAnalysis {
  overallConfidence: "PROBABLE" | "AI_ASSISTED_POSSIBLE" | "INCONCLUSIVE";
  summaryNote: string;
  transcript?: string;
  detectedClues: string[];
  candidates: Array<{
    title: string;
    releaseYear?: string;
    mediaCategory: "MOVIE" | "TV";
    confidence: "PROBABLE" | "AI_ASSISTED_POSSIBLE" | "INCONCLUSIVE";
    matchReason: string;
  }>;
}

const geminiAnalysisSchema = z.object({
  overallConfidence: z.enum(["PROBABLE", "AI_ASSISTED_POSSIBLE", "INCONCLUSIVE"]),
  summaryNote: z.string().max(1000),
  detectedClues: z.array(z.string().max(240)).max(12),
  candidates: z
    .array(
      z.object({
        title: z.string().trim().min(1).max(200),
        releaseYear: z.string().max(16).optional(),
        mediaCategory: z.enum(["MOVIE", "TV"]),
        confidence: z.enum(["PROBABLE", "AI_ASSISTED_POSSIBLE", "INCONCLUSIVE"]),
        matchReason: z.string().max(500),
      })
    )
    .max(5),
});

function parseGeminiAnalysis(rawText: string | undefined): GeminiMovieAnalysis {
  const parsedJson = JSON.parse((rawText ?? "{}").trim());
  return geminiAnalysisSchema.parse(parsedJson);
}

function createGeminiClient(): GoogleGenAI {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    throw new Error("GEMINI_API_KEY is not configured on the backend server.");
  }
  return new GoogleGenAI({
    apiKey,
    httpOptions: {
      headers: {
        "User-Agent": "aistudio-build",
      },
    },
  });
}

async function withRetry<T>(fn: () => Promise<T>, maxRetries = 2): Promise<T> {
  let lastError: unknown;
  for (let attempt = 0; attempt <= maxRetries; attempt++) {
    try {
      return await fn();
    } catch (err) {
      lastError = err;
      if (attempt < maxRetries) {
        await new Promise((r) => setTimeout(r, 400 * Math.pow(2, attempt)));
      }
    }
  }
  throw lastError;
}

export async function analyzeMovieFramesWithGemini(
  frames: VisualFrameInput[]
): Promise<GeminiMovieAnalysis> {
  const ai = createGeminiClient();

  const imageParts = frames.slice(0, 4).map((frame) => ({
    inlineData: {
      mimeType: frame.mime_type || "image/jpeg",
      data: frame.image_base64,
    },
  }));

  const promptText = [
    "Analyze these captured scene frame(s) from a movie or TV series.",
    "Identify visible visual clues (actors/characters, costumes, props, typography/subtitles, cinematography, locations).",
    "Suggest up to 3 candidate movies or TV series ONLY if the visual evidence genuinely supports them.",
    "CRITICAL HONESTY RULES:",
    "- Do NOT claim 100% certainty. Use 'PROBABLE' only when multiple unmistakable visual clues align, 'AI_ASSISTED_POSSIBLE' for plausible visual matches, or 'INCONCLUSIVE' when the image is blurry, generic, or unrecognizable.",
    "- If unrecognizable, return an empty candidates array and overallConfidence = 'INCONCLUSIVE'.",
  ].join("\n");

  const response = await withRetry(() =>
    ai.models.generateContent({
      model: "gemini-4-hydrogen",
      contents: {
        parts: [...imageParts, { text: promptText }],
      },
      config: {
        systemInstruction:
          "You are a media identification assistant for SoundScene. Be conservative, evidence-based, and honest about uncertainty.",
        responseMimeType: "application/json",
        responseSchema: {
          type: Type.OBJECT,
          properties: {
            overallConfidence: {
              type: Type.STRING,
              enum: ["PROBABLE", "AI_ASSISTED_POSSIBLE", "INCONCLUSIVE"],
            },
            summaryNote: { type: Type.STRING },
            detectedClues: {
              type: Type.ARRAY,
              items: { type: Type.STRING },
            },
            candidates: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  title: { type: Type.STRING },
                  releaseYear: { type: Type.STRING },
                  mediaCategory: { type: Type.STRING, enum: ["MOVIE", "TV"] },
                  confidence: {
                    type: Type.STRING,
                    enum: ["PROBABLE", "AI_ASSISTED_POSSIBLE", "INCONCLUSIVE"],
                  },
                  matchReason: { type: Type.STRING },
                },
                required: ["title", "mediaCategory", "confidence", "matchReason"],
              },
            },
          },
          required: ["overallConfidence", "summaryNote", "detectedClues", "candidates"],
        },
      },
    })
  );

  return parseGeminiAnalysis(response.text);
}

export async function analyzeMovieAudioWithGemini(
  audioBase64: string,
  mimeType: string
): Promise<GeminiMovieAnalysis> {
  const ai = createGeminiClient();

  // Step 1: Transcribe dialogue / spoken clues via gemini-3.5-transcribe
  let transcript = "";
  try {
    const transcriptionResponse = await withRetry(() =>
      ai.models.generateContent({
        model: "gemini-3.5-transcribe",
        contents: {
          parts: [
            {
              inlineData: {
                mimeType: mimeType || "audio/wav",
                data: audioBase64,
              },
            },
            {
              text: "Transcribe any intelligible spoken movie/TV dialogue and note key non-speech audio cues (e.g., sirens, orchestral score, explosions). If silent or unintelligible, say '[unintelligible]'.",
            },
          ],
        },
      })
    );
    transcript = (transcriptionResponse.text ?? "").trim();
  } catch {
    transcript = "";
  }

  if (!transcript || transcript === "[unintelligible]" || transcript.length < 6) {
    return {
      overallConfidence: "INCONCLUSIVE",
      summaryNote:
        "No clear spoken dialogue or distinctive movie audio cues were detected in this clip. Try recording closer to the speakers during a dialogue scene.",
      transcript: transcript || undefined,
      detectedClues: [],
      candidates: [],
    };
  }

  // Step 2: Contextual dialogue matching via gemini-4-hydrogen (never claims exact match on generic lines)
  const analysisResponse = await withRetry(() =>
    ai.models.generateContent({
      model: "gemini-4-hydrogen",
      contents: [
        `Transcript & audio cues from an 8-second film/TV clip:\n"${transcript}"`,
        "Evaluate whether this dialogue contains distinctive character names, iconic quotes, or specific plot references.",
        "CRITICAL HONESTY RULES:",
        "- Do NOT guess a movie from generic everyday phrases like 'How are you?' or 'Let's go'.",
        "- Never claim an exact fingerprint match from dialogue alone. Use 'PROBABLE' only for highly distinctive quotes, 'AI_ASSISTED_POSSIBLE' for plausible matches, or 'INCONCLUSIVE' with empty candidates when generic.",
      ].join("\n"),
      config: {
        systemInstruction:
          "You are a film and television dialogue analyst. Never fabricate matches from generic conversation.",
        responseMimeType: "application/json",
        responseSchema: {
          type: Type.OBJECT,
          properties: {
            overallConfidence: {
              type: Type.STRING,
              enum: ["PROBABLE", "AI_ASSISTED_POSSIBLE", "INCONCLUSIVE"],
            },
            summaryNote: { type: Type.STRING },
            detectedClues: {
              type: Type.ARRAY,
              items: { type: Type.STRING },
            },
            candidates: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  title: { type: Type.STRING },
                  releaseYear: { type: Type.STRING },
                  mediaCategory: { type: Type.STRING, enum: ["MOVIE", "TV"] },
                  confidence: {
                    type: Type.STRING,
                    enum: ["PROBABLE", "AI_ASSISTED_POSSIBLE", "INCONCLUSIVE"],
                  },
                  matchReason: { type: Type.STRING },
                },
                required: ["title", "mediaCategory", "confidence", "matchReason"],
              },
            },
          },
          required: ["overallConfidence", "summaryNote", "detectedClues", "candidates"],
        },
      },
    })
  );

  const parsed = parseGeminiAnalysis(analysisResponse.text);
  return {
    ...parsed,
    transcript,
  };
}
