const TMDB_BASE = "https://api.themoviedb.org/3";
const TMDB_IMAGE_BASE = "https://image.tmdb.org/t/p";

export interface WatchProviderItem {
  provider_id: number;
  provider_name: string;
  logo_url?: string | null;
  access_type: "STREAM" | "FREE" | "RENT" | "BUY";
}

export interface MovieWatchAvailability {
  region: string;
  watch_page_url?: string | null;
  providers: WatchProviderItem[];
}

export interface TmdbMovieMedia {
  tmdb_id: number;
  media_category: "MOVIE" | "TV";
  title: string;
  original_title?: string | null;
  release_year?: string | null;
  release_date?: string | null;
  genres: string[];
  overview: string;
  poster_url?: string | null;
  backdrop_url?: string | null;
  vote_average?: number | null;
  runtime_minutes?: number | null;
  director?: string | null;
  cast: Array<{
    id: number;
    name: string;
    character?: string | null;
    profile_url?: string | null;
  }>;
  trailer_url?: string | null;
  number_of_seasons?: number | null;
  watch_availability?: MovieWatchAvailability | null;
}

const MOVIE_GENRES: Record<number, string> = {
  28: "Action",
  12: "Adventure",
  16: "Animation",
  35: "Comedy",
  80: "Crime",
  99: "Documentary",
  18: "Drama",
  10751: "Family",
  14: "Fantasy",
  36: "History",
  27: "Horror",
  10402: "Music",
  9648: "Mystery",
  10749: "Romance",
  878: "Science Fiction",
  10770: "TV Movie",
  53: "Thriller",
  10752: "War",
  37: "Western",
};

function getAuthHeaders(): { headers: Record<string, string>; apiKeyParam?: string } {
  const bearer = process.env.TMDB_API_READ_ACCESS_TOKEN;
  const apiKey = process.env.TMDB_API_KEY;
  if (bearer) {
    return { headers: { Authorization: `Bearer ${bearer}`, Accept: "application/json" } };
  }
  if (apiKey) {
    return { headers: { Accept: "application/json" }, apiKeyParam: apiKey };
  }
  throw new Error("TMDB credentials (TMDB_API_READ_ACCESS_TOKEN or TMDB_API_KEY) are not configured on the backend.");
}

async function tmdbFetch<T>(path: string, params: Record<string, string> = {}): Promise<T> {
  const auth = getAuthHeaders();
  const url = new URL(`${TMDB_BASE}${path}`);
  for (const [k, v] of Object.entries(params)) {
    url.searchParams.set(k, v);
  }
  if (auth.apiKeyParam) {
    url.searchParams.set("api_key", auth.apiKeyParam);
  }

  let lastErr: unknown;
  for (let attempt = 0; attempt < 3; attempt++) {
    try {
      const response = await fetch(url.toString(), {
        headers: auth.headers,
        signal: AbortSignal.timeout(10_000),
      });
      if (response.status === 429 || response.status >= 500) {
        if (attempt < 2) {
          await new Promise((r) => setTimeout(r, 350 * Math.pow(2, attempt)));
          continue;
        }
      }
      if (!response.ok) {
        throw new Error(`TMDB request failed with status ${response.status}`);
      }
      return (await response.json()) as T;
    } catch (err) {
      lastErr = err;
      if (attempt < 2) {
        await new Promise((r) => setTimeout(r, 350 * Math.pow(2, attempt)));
      }
    }
  }
  throw lastErr;
}

function sanitizeSafeImagePath(path: unknown): string | null {
  return typeof path === "string" && /^\/[A-Za-z0-9_.-]+\.(jpg|jpeg|png|webp)$/i.test(path)
    ? path
    : null;
}

function sanitizeTmdbWatchUrl(raw: unknown): string | null {
  if (typeof raw !== "string" || !raw.trim()) return null;
  try {
    const parsed = new URL(raw.trim());
    return parsed.protocol === "https:" ? parsed.toString() : null;
  } catch {
    return null;
  }
}

export function extractWatchAvailability(
  watchProvidersRoot: any,
  preferredRegion = "US"
): MovieWatchAvailability | null {
  const results = watchProvidersRoot?.results;
  if (!results || typeof results !== "object") return null;

  const cleanRegion = /^[A-Z]{2}$/.test(preferredRegion.toUpperCase())
    ? preferredRegion.toUpperCase()
    : "US";

  const regionKey = results[cleanRegion]
    ? cleanRegion
    : results.US
      ? "US"
      : Object.keys(results)[0];

  if (!regionKey || !results[regionKey]) return null;
  const entry = results[regionKey];

  const providers: WatchProviderItem[] = [];
  const seen = new Set<string>();

  const pushBucket = (list: any, accessType: WatchProviderItem["access_type"]) => {
    if (!Array.isArray(list)) return;
    for (const p of list) {
      if (!p || typeof p.provider_name !== "string" || typeof p.provider_id !== "number") {
        continue;
      }
      const dedupeKey = `${accessType}:${p.provider_id}`;
      if (seen.has(dedupeKey)) continue;
      seen.add(dedupeKey);
      const logoPath = sanitizeSafeImagePath(p.logo_path);
      providers.push({
        provider_id: p.provider_id,
        provider_name: p.provider_name,
        logo_url: logoPath ? `${TMDB_IMAGE_BASE}/w92${logoPath}` : null,
        access_type: accessType,
      });
    }
  };

  pushBucket(entry.flatrate, "STREAM");
  pushBucket(entry.free, "FREE");
  pushBucket(entry.ads, "FREE");
  pushBucket(entry.rent, "RENT");
  pushBucket(entry.buy, "BUY");

  return {
    region: regionKey,
    watch_page_url: sanitizeTmdbWatchUrl(entry.link),
    providers: providers.slice(0, 16),
  };
}

function mapSummary(
  raw: any,
  mediaCategory: "MOVIE" | "TV",
  region = "US"
): TmdbMovieMedia {
  const releaseDate: string | null = raw.release_date || raw.first_air_date || null;
  const genres: string[] = Array.isArray(raw.genres)
    ? raw.genres.map((g: any) => g.name).filter(Boolean)
    : Array.isArray(raw.genre_ids)
      ? raw.genre_ids.map((id: number) => MOVIE_GENRES[id]).filter(Boolean)
      : [];

  const crew: any[] = raw.credits?.crew || [];
  const director =
    crew.find((c) => c.job === "Director")?.name ||
    (Array.isArray(raw.created_by) && raw.created_by[0]?.name) ||
    null;

  const cast = Array.isArray(raw.credits?.cast)
    ? raw.credits.cast.slice(0, 15).map((c: any) => ({
        id: c.id,
        name: c.name,
        character: c.character || null,
        profile_url: c.profile_path ? `${TMDB_IMAGE_BASE}/w185${c.profile_path}` : null,
      }))
    : [];

  const videos: any[] = raw.videos?.results || [];
  const youtubeTrailer = videos.find(
    (v) =>
      v.site === "YouTube" &&
      (v.type === "Trailer" || v.type === "Teaser") &&
      typeof v.key === "string" &&
      /^[A-Za-z0-9_-]{6,32}$/.test(v.key)
  );

  const posterPath = sanitizeSafeImagePath(raw.poster_path);
  const backdropPath = sanitizeSafeImagePath(raw.backdrop_path);
  const watchAvailability = raw["watch/providers"]
    ? extractWatchAvailability(raw["watch/providers"], region)
    : null;

  return {
    tmdb_id: raw.id,
    media_category: mediaCategory,
    title: raw.title || raw.name || "Untitled",
    original_title: raw.original_title || raw.original_name || null,
    release_year: releaseDate ? releaseDate.slice(0, 4) : null,
    release_date: releaseDate,
    genres,
    overview: raw.overview || "",
    poster_url: posterPath ? `${TMDB_IMAGE_BASE}/w500${posterPath}` : null,
    backdrop_url: backdropPath ? `${TMDB_IMAGE_BASE}/w780${backdropPath}` : null,
    vote_average: typeof raw.vote_average === "number" ? raw.vote_average : null,
    runtime_minutes:
      typeof raw.runtime === "number"
        ? raw.runtime
        : Array.isArray(raw.episode_run_time) && typeof raw.episode_run_time[0] === "number"
          ? raw.episode_run_time[0]
          : null,
    director,
    cast,
    trailer_url: youtubeTrailer ? `https://www.youtube.com/watch?v=${youtubeTrailer.key}` : null,
    number_of_seasons: typeof raw.number_of_seasons === "number" ? raw.number_of_seasons : null,
    watch_availability: watchAvailability,
  };
}

export async function searchTmdbMovies(query: string): Promise<TmdbMovieMedia[]> {
  const data = await tmdbFetch<any>("/search/movie", {
    query,
    include_adult: "false",
    language: "en-US",
  });
  return (data.results || []).slice(0, 20).map((r: any) => mapSummary(r, "MOVIE"));
}

export async function searchTmdbTv(query: string): Promise<TmdbMovieMedia[]> {
  const data = await tmdbFetch<any>("/search/tv", {
    query,
    include_adult: "false",
    language: "en-US",
  });
  return (data.results || []).slice(0, 20).map((r: any) => mapSummary(r, "TV"));
}

export async function getPopularTmdbMovies(): Promise<TmdbMovieMedia[]> {
  const data = await tmdbFetch<any>("/movie/popular", { language: "en-US", page: "1" });
  return (data.results || []).slice(0, 20).map((r: any) => mapSummary(r, "MOVIE"));
}

export async function getTrendingTmdbMovies(): Promise<TmdbMovieMedia[]> {
  const data = await tmdbFetch<any>("/trending/movie/week", { language: "en-US" });
  return (data.results || []).slice(0, 20).map((r: any) => mapSummary(r, "MOVIE"));
}

export async function getTmdbMovieDetails(id: number, region = "US"): Promise<TmdbMovieMedia> {
  const data = await tmdbFetch<any>(`/movie/${id}`, {
    language: "en-US",
    append_to_response: "credits,videos,watch/providers",
  });
  return mapSummary(data, "MOVIE", region);
}

export async function getTmdbTvDetails(id: number, region = "US"): Promise<TmdbMovieMedia> {
  const data = await tmdbFetch<any>(`/tv/${id}`, {
    language: "en-US",
    append_to_response: "credits,videos,watch/providers",
  });
  return mapSummary(data, "TV", region);
}

export async function getTmdbMovieRecommendations(id: number): Promise<TmdbMovieMedia[]> {
  const data = await tmdbFetch<any>(`/movie/${id}/recommendations`, {
    language: "en-US",
    page: "1",
  });
  return (data.results || []).slice(0, 12).map((r: any) => mapSummary(r, "MOVIE"));
}
