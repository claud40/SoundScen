import { Router } from "express";
import { z } from "zod";
import { recognitionRateLimiter } from "../middleware/security.js";
import {
  analyzeMovieAudioWithGemini,
  analyzeMovieFramesWithGemini,
} from "../services/geminiService.js";
import {
  getMusicRecognitionStatus,
  recognizeMusicAudio,
} from "../services/musicRecognition/index.js";
import {
  discoverMovieSources,
  discoverMusicSources,
} from "../services/contentDiscoveryService.js";
import { searchPublicMusicCatalog } from "../services/musicService.js";
import {
  getPopularTmdbMovies,
  getTmdbMovieDetails,
  getTmdbMovieRecommendations,
  getTmdbTvDetails,
  getTrendingTmdbMovies,
  searchTmdbMovies,
  searchTmdbTv,
} from "../services/tmdbService.js";

export const apiRouter = Router();

const querySchema = z.object({
  query: z.string().trim().min(1).max(120),
});

const numericIdSchema = z.coerce.number().int().positive();

const base64PayloadRegex = /^[A-Za-z0-9+/=\r\n]+$/;

const movieAudioSchema = z.object({
  audio_base64: z.string().min(64).max(8_000_000).regex(base64PayloadRegex),
  mime_type: z.enum(["audio/wav", "audio/mpeg", "audio/mp4", "audio/ogg"]).default("audio/wav"),
  duration_seconds: z.number().int().min(1).max(20).optional(),
});

const movieVisualSchema = z.object({
  frames: z
    .array(
      z.object({
        image_base64: z.string().min(64).max(4_000_000).regex(base64PayloadRegex),
        mime_type: z.enum(["image/jpeg", "image/png", "image/webp"]).default("image/jpeg"),
      })
    )
    .min(1)
    .max(4),
});

function logUpstreamFailure(context: string, err: unknown): void {
  const detail = err instanceof Error ? err.message : "unknown error";
  console.error(JSON.stringify({ event: "upstream_error", context, detail }));
}

apiRouter.get("/health", (_req, res) => {
  const musicStatus = getMusicRecognitionStatus();
  res.json({
    status: "ok",
    services: {
      geminiConfigured: Boolean(process.env.GEMINI_API_KEY),
      tmdbConfigured: Boolean(process.env.TMDB_API_READ_ACCESS_TOKEN || process.env.TMDB_API_KEY),
      musicRecognitionConfigured: musicStatus.configured,
      musicRecognitionProvider: musicStatus.provider,
    },
  });
});

// --- TMDB Metadata Endpoints ---
apiRouter.get("/tmdb/search/movie", async (req, res) => {
  const parsed = querySchema.safeParse(req.query);
  if (!parsed.success) {
    res.status(400).json({ error: "A valid search query is required." });
    return;
  }
  try {
    const results = await searchTmdbMovies(parsed.data.query);
    res.json({ results, attribution: "Powered by TMDB" });
  } catch (err) {
    logUpstreamFailure("tmdb_search_movie", err);
    res.status(502).json({ error: "Failed to query TMDB." });
  }
});

apiRouter.get("/tmdb/search/tv", async (req, res) => {
  const parsed = querySchema.safeParse(req.query);
  if (!parsed.success) {
    res.status(400).json({ error: "A valid search query is required." });
    return;
  }
  try {
    const results = await searchTmdbTv(parsed.data.query);
    res.json({ results, attribution: "Powered by TMDB" });
  } catch (err) {
    logUpstreamFailure("tmdb_search_tv", err);
    res.status(502).json({ error: "Failed to query TMDB." });
  }
});

apiRouter.get("/tmdb/movies/popular", async (_req, res) => {
  try {
    const results = await getPopularTmdbMovies();
    res.json({ results, attribution: "Powered by TMDB" });
  } catch (err) {
    logUpstreamFailure("tmdb_popular_movies", err);
    res.status(502).json({ error: "Failed to load popular movies." });
  }
});

apiRouter.get("/tmdb/movies/trending", async (_req, res) => {
  try {
    const results = await getTrendingTmdbMovies();
    res.json({ results, attribution: "Powered by TMDB" });
  } catch (err) {
    logUpstreamFailure("tmdb_trending_movies", err);
    res.status(502).json({ error: "Failed to load trending movies." });
  }
});

apiRouter.get("/tmdb/movie/:id", async (req, res) => {
  const idParsed = numericIdSchema.safeParse(req.params.id);
  if (!idParsed.success) {
    res.status(400).json({ error: "Invalid TMDB movie ID." });
    return;
  }
  try {
    const details = await getTmdbMovieDetails(idParsed.data);
    res.json(details);
  } catch (err) {
    logUpstreamFailure("tmdb_movie_details", err);
    res.status(502).json({ error: "Failed to fetch movie details." });
  }
});

apiRouter.get("/tmdb/tv/:id", async (req, res) => {
  const idParsed = numericIdSchema.safeParse(req.params.id);
  if (!idParsed.success) {
    res.status(400).json({ error: "Invalid TMDB TV show ID." });
    return;
  }
  try {
    const details = await getTmdbTvDetails(idParsed.data);
    res.json(details);
  } catch (err) {
    logUpstreamFailure("tmdb_tv_details", err);
    res.status(502).json({ error: "Failed to fetch TV show details." });
  }
});

apiRouter.get("/tmdb/movie/:id/recommendations", async (req, res) => {
  const idParsed = numericIdSchema.safeParse(req.params.id);
  if (!idParsed.success) {
    res.status(400).json({ error: "Invalid TMDB movie ID." });
    return;
  }
  try {
    const results = await getTmdbMovieRecommendations(idParsed.data);
    res.json({ results, attribution: "Powered by TMDB" });
  } catch (err) {
    logUpstreamFailure("tmdb_movie_recommendations", err);
    res.status(502).json({ error: "Failed to fetch recommendations." });
  }
});

// --- Music Endpoints ---
apiRouter.get("/music/recognition-status", (_req, res) => {
  res.json(getMusicRecognitionStatus());
});

apiRouter.post("/recognize/music", recognitionRateLimiter, async (req, res) => {
  const parsed = movieAudioSchema.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({ error: "Invalid music audio recognition payload." });
    return;
  }
  try {
    const result = await recognizeMusicAudio(
      parsed.data.audio_base64,
      parsed.data.mime_type
    );
    if (result.status === "not_configured") {
      res.status(503).json(result);
      return;
    }
    res.json(result);
  } catch (err) {
    logUpstreamFailure("recognize_music", err);
    res.status(502).json({
      error: "Failed to identify song through the music recognition service.",
    });
  }
});

apiRouter.get("/music/search", async (req, res) => {
  const parsed = querySchema.safeParse(req.query);
  if (!parsed.success) {
    res.status(400).json({ error: "A valid search query is required." });
    return;
  }
  try {
    const results = await searchPublicMusicCatalog(parsed.data.query);
    res.json({ results });
  } catch (err) {
    logUpstreamFailure("music_search", err);
    res.status(502).json({ error: "Music search failed." });
  }
});

// --- Content Discovery Endpoints (Supported Listen & Watch Sources) ---
const musicDiscoverSchema = z.object({
  title: z.string().trim().min(1).max(160),
  artist: z.string().trim().max(160).default(""),
  album: z.string().trim().max(160).optional(),
});

apiRouter.get("/discover/music", async (req, res) => {
  const parsed = musicDiscoverSchema.safeParse(req.query);
  if (!parsed.success) {
    res.status(400).json({ error: "Valid song title is required to discover listening sources." });
    return;
  }
  try {
    const result = await discoverMusicSources(parsed.data);
    res.json(result);
  } catch (err) {
    logUpstreamFailure("discover_music", err);
    res.status(502).json({ error: "Failed to check supported music listening sources." });
  }
});

const regionQuerySchema = z.object({
  region: z
    .string()
    .trim()
    .regex(/^[A-Za-z]{2}$/)
    .transform((v) => v.toUpperCase())
    .default("US"),
});

apiRouter.get("/discover/movie/:category/:id", async (req, res) => {
  const categoryRaw = String(req.params.category || "").toUpperCase();
  if (categoryRaw !== "MOVIE" && categoryRaw !== "TV") {
    res.status(400).json({ error: "Category must be MOVIE or TV." });
    return;
  }
  const idParsed = numericIdSchema.safeParse(req.params.id);
  if (!idParsed.success) {
    res.status(400).json({ error: "Invalid TMDB media ID." });
    return;
  }
  const regionParsed = regionQuerySchema.safeParse(req.query);
  const region = regionParsed.success ? regionParsed.data.region : "US";
  try {
    const result = await discoverMovieSources({
      tmdbId: idParsed.data,
      mediaCategory: categoryRaw,
      region,
    });
    res.json(result);
  } catch (err) {
    logUpstreamFailure("discover_movie", err);
    res.status(502).json({ error: "Failed to check supported movie watch sources." });
  }
});

// --- Movie Recognition Endpoints (Gemini + TMDB enrichment) ---
async function enrichCandidatesWithTmdb(
  candidates: Array<{
    title: string;
    releaseYear?: string;
    mediaCategory: "MOVIE" | "TV";
    confidence: "PROBABLE" | "AI_ASSISTED_POSSIBLE" | "INCONCLUSIVE";
    matchReason: string;
  }>,
  transcript?: string
) {
  const enriched = [];
  for (const candidate of candidates.slice(0, 3)) {
    const list =
      candidate.mediaCategory === "TV"
        ? await searchTmdbTv(candidate.title)
        : await searchTmdbMovies(candidate.title);
    if (list.length > 0) {
      const matched =
        (candidate.releaseYear
          ? list.find((m) => m.release_year === candidate.releaseYear)
          : undefined) || list[0];
      const fullDetails =
        candidate.mediaCategory === "TV"
          ? await getTmdbTvDetails(matched.tmdb_id)
          : await getTmdbMovieDetails(matched.tmdb_id);
      enriched.push({
        media: fullDetails,
        confidence: candidate.confidence,
        match_reason: candidate.matchReason,
        visual_clues: [],
        transcript_snippet: transcript ?? null,
      });
    }
  }
  return enriched;
}

apiRouter.post("/recognize/movie/audio", recognitionRateLimiter, async (req, res) => {
  const parsed = movieAudioSchema.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({ error: "Invalid audio recognition payload." });
    return;
  }
  try {
    const analysis = await analyzeMovieAudioWithGemini(
      parsed.data.audio_base64,
      parsed.data.mime_type
    );
    const enriched =
      analysis.candidates.length > 0
        ? await enrichCandidatesWithTmdb(analysis.candidates, analysis.transcript)
        : [];

    res.json({
      method: "MOVIE_AUDIO",
      overall_confidence: enriched.length === 0 ? "INCONCLUSIVE" : analysis.overallConfidence,
      summary_note: analysis.summaryNote,
      transcript: analysis.transcript ?? null,
      detected_clues: analysis.detectedClues,
      candidates: enriched,
    });
  } catch (err) {
    logUpstreamFailure("recognize_movie_audio", err);
    res.status(502).json({
      error: "Failed to process movie audio recognition.",
    });
  }
});

apiRouter.post("/recognize/movie/visual", recognitionRateLimiter, async (req, res) => {
  const parsed = movieVisualSchema.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({ error: "Provide 1 to 4 valid JPEG/PNG/WebP frames." });
    return;
  }
  try {
    const analysis = await analyzeMovieFramesWithGemini(parsed.data.frames);
    const enriched =
      analysis.candidates.length > 0
        ? await enrichCandidatesWithTmdb(analysis.candidates)
        : [];

    res.json({
      method: "MOVIE_VISUAL",
      overall_confidence: enriched.length === 0 ? "INCONCLUSIVE" : analysis.overallConfidence,
      summary_note: analysis.summaryNote,
      transcript: null,
      detected_clues: analysis.detectedClues,
      candidates: enriched,
    });
  } catch (err) {
    logUpstreamFailure("recognize_movie_visual", err);
    res.status(502).json({
      error: "Failed to process visual movie recognition.",
    });
  }
});
