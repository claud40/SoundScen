export interface MusicTrackDto {
  id: string;
  title: string;
  artist: string;
  album?: string | null;
  artwork_url?: string | null;
  preview_url?: string | null;
  release_date?: string | null;
  genre?: string | null;
  external_links: Array<{ provider: string; url: string }>;
  isrc?: string | null;
}

function sanitizeHttpsUrl(raw: unknown): string | null {
  if (typeof raw !== "string" || !raw.trim()) return null;
  try {
    const parsed = new URL(raw);
    return parsed.protocol === "https:" ? parsed.toString() : null;
  } catch {
    return null;
  }
}

export async function searchPublicMusicCatalog(query: string): Promise<MusicTrackDto[]> {
  const url = new URL("https://itunes.apple.com/search");
  url.searchParams.set("term", query);
  url.searchParams.set("media", "music");
  url.searchParams.set("entity", "song");
  url.searchParams.set("limit", "20");

  const response = await fetch(url.toString(), {
    headers: { Accept: "application/json" },
    signal: AbortSignal.timeout(8_000),
  });

  if (!response.ok) {
    throw new Error(`Music catalog search failed with status ${response.status}`);
  }

  const json = (await response.json()) as { results?: any[] };
  return (json.results || []).map((item) => {
    const artwork =
      typeof item.artworkUrl100 === "string"
        ? sanitizeHttpsUrl(item.artworkUrl100.replace("100x100bb", "600x600bb"))
        : null;

    const previewUrl = sanitizeHttpsUrl(item.previewUrl);

    const links: Array<{ provider: string; url: string }> = [];
    const safeTrackUrl = sanitizeHttpsUrl(item.trackViewUrl);
    if (safeTrackUrl) {
      links.push({ provider: "Apple Music", url: safeTrackUrl });
    }

    return {
      id: `itunes_${item.trackId}`,
      title: item.trackName || "Unknown Track",
      artist: item.artistName || "Unknown Artist",
      album: item.collectionName || null,
      artwork_url: artwork,
      preview_url: previewUrl,
      release_date: item.releaseDate ? String(item.releaseDate).slice(0, 10) : null,
      genre: item.primaryGenreName || null,
      external_links: links,
      isrc: null,
    };
  });
}
