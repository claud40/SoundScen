import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  Camera,
  ChevronRight,
  Cloud,
  FileText,
  Heart,
  HelpCircle,
  History,
  Info,
  LogOut,
  Mic,
  Palette,
  Search,
  SearchX,
  Settings,
  Shield,
  Star,
  Trash2,
  User,
  X,
} from 'lucide-react';
import { SAMPLE_MOVIES, SAMPLE_MUSIC_TRACKS } from '../../data/sampleCatalog';
import {
  DiscoveryRecord,
  FavouriteItem,
  MovieMedia,
  MusicTrack,
  PreviewRoute,
  ThemeMode,
  UserProfile,
  UserSettings,
} from '../../types/soundscene';
import {
  EmptyStateView,
  ErrorStateView,
  LoadingStateView,
  MediaArtwork,
  MediaRowCard,
  OfflineBanner,
  TmdbAttributionFooter,
} from '../BrandVisuals';

/* ============================================================================
 * 1. DISCOVERIES SCREEN
 * ========================================================================== */

export function DiscoveriesScreen({
  discoveries,
  favouriteKeys,
  onOpenRecord,
  onToggleFavourite,
  onDeleteRecord,
  onClearAll,
  onExplore,
}: {
  discoveries: DiscoveryRecord[];
  favouriteKeys: Set<string>;
  onOpenRecord: (record: DiscoveryRecord) => void;
  onToggleFavourite: (record: DiscoveryRecord) => void;
  onDeleteRecord: (id: string) => void;
  onClearAll: () => void;
  onExplore: () => void;
}) {
  const [filter, setFilter] = useState<'ALL' | 'MUSIC' | 'MOVIES'>('ALL');
  const [query, setQuery] = useState('');
  const [confirmClear, setConfirmClear] = useState(false);

  const filtered = discoveries.filter((item) => {
    const matchesCategory =
      filter === 'ALL' ||
      (filter === 'MUSIC' && item.mediaCategory === 'MUSIC') ||
      (filter === 'MOVIES' && item.mediaCategory !== 'MUSIC');
    const q = query.trim().toLowerCase();
    const matchesQuery =
      !q || item.title.toLowerCase().includes(q) || item.subtitle.toLowerCase().includes(q);
    return matchesCategory && matchesQuery;
  });

  return (
    <div className="flex flex-col min-h-full pb-6">
      <div className="px-4 min-[360px]:px-5 @md:px-7 pt-4 pb-3 space-y-3">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h1 className="text-2xl font-bold text-[#0A1222] dark:text-white">Discoveries</h1>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7] tabular-nums">
              {discoveries.length === 0
                ? 'Your identified songs and movies'
                : `${discoveries.length} item${discoveries.length === 1 ? '' : 's'} saved`}
            </p>
          </div>
          {discoveries.length > 0 && (
            <button
              type="button"
              onClick={() => setConfirmClear(true)}
              className="min-h-[44px] px-3 rounded-xl bg-[#FF5A67]/12 border border-[#FF5A67]/30 text-xs font-semibold text-[#FF5A67] inline-flex items-center gap-1.5 cursor-pointer"
            >
              <Trash2 className="w-3.5 h-3.5" />
              <span>Clear</span>
            </button>
          )}
        </div>

        {/* Search Field */}
        <div className="relative">
          <Search className="w-4 h-4 text-[#258BFF] dark:text-[#40D9FF] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search discoveries..."
            className="w-full min-h-[44px] pl-10 pr-10 rounded-xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] text-sm text-[#0A1222] dark:text-white placeholder:text-slate-400 dark:placeholder:text-[#6B7B9C] focus:outline-none focus:border-[#258BFF]"
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery('')}
              aria-label="Clear search"
              className="w-10 h-10 flex items-center justify-center absolute right-1 top-1/2 -translate-y-1/2 text-slate-400 cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </div>

        {/* Segmented Filter */}
        <div className="grid grid-cols-3 gap-1 p-1 rounded-xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F]">
          {(['ALL', 'MUSIC', 'MOVIES'] as const).map((tab) => {
            const active = filter === tab;
            return (
              <button
                key={tab}
                type="button"
                onClick={() => setFilter(tab)}
                className={`min-h-[40px] rounded-lg text-xs font-semibold transition-colors cursor-pointer ${
                  active
                    ? 'bg-[#258BFF] text-white'
                    : 'text-slate-600 dark:text-[#9AA8C7] hover:text-[#0A1222] dark:hover:text-white'
                }`}
              >
                {tab === 'ALL' ? 'All' : tab === 'MUSIC' ? 'Music' : 'Movies'}
              </button>
            );
          })}
        </div>
      </div>

      {filtered.length === 0 ? (
        <EmptyStateView
          icon={<History className="w-7 h-7" />}
          title={query ? 'No Matching Discoveries' : 'No Discoveries Yet'}
          subtitle={
            query
              ? `No history items match "${query}".`
              : 'Songs and movies you identify appear here for offline access.'
          }
          actionLabel={query ? 'Clear Search' : 'Explore Popular Media'}
          onAction={() => (query ? setQuery('') : onExplore())}
        />
      ) : (
        <div className="px-4 min-[360px]:px-5 @md:px-7 space-y-2.5 @md:grid @md:grid-cols-2 @md:gap-3 @md:space-y-0">
          {filtered.map((record) => {
            const dateLabel = new Date(record.recognisedAtMillis).toLocaleDateString(undefined, {
              month: 'short',
              day: 'numeric',
              year: 'numeric',
            });
            const isFav = favouriteKeys.has(`${record.mediaCategory}:${record.externalId}`);
            return (
              <div key={record.id} className="flex items-center gap-2">
                <div className="flex-1 min-w-0">
                  <MediaRowCard
                    title={record.title}
                    subtitle={record.subtitle}
                    metaLine={`${record.mediaCategory === 'MUSIC' ? 'Music' : 'Movie'} · ${dateLabel}${
                      record.isSampleData ? ' · Sample' : ''
                    }`}
                    artworkUrl={record.artworkUrl}
                    paletteSeed={record.paletteSeed}
                    category={record.mediaCategory}
                    isFavourite={isFav}
                    onToggleFavourite={() => onToggleFavourite(record)}
                    onClick={() => onOpenRecord(record)}
                  />
                </div>
                <button
                  type="button"
                  onClick={() => onDeleteRecord(record.id)}
                  aria-label={`Delete ${record.title}`}
                  className="w-11 h-11 rounded-xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] flex items-center justify-center text-slate-400 hover:text-[#FF5A67] transition-colors shrink-0 cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            );
          })}
        </div>
      )}

      {confirmClear && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4 min-[360px]:p-5">
          <div className="w-full max-w-xs max-h-[85dvh] overflow-y-auto rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-5 space-y-4">
            <h3 className="text-base font-bold text-[#0A1222] dark:text-white">
              Clear Discovery History?
            </h3>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
              This removes all saved music and movie discovery history from this preview session.
            </p>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setConfirmClear(false)}
                className="min-h-[44px] px-4 rounded-xl text-xs font-semibold text-slate-600 dark:text-[#9AA8C7] cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  onClearAll();
                  setConfirmClear(false);
                }}
                className="min-h-[44px] px-4 rounded-xl bg-[#FF5A67] text-white text-xs font-semibold cursor-pointer"
              >
                Clear All
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 2. FAVOURITES SCREEN
 * ========================================================================== */

export function FavouritesScreen({
  favourites,
  onBack,
  onRemoveFavourite,
  onOpenFavourite,
  onExplore,
}: {
  favourites: FavouriteItem[];
  onBack: () => void;
  onRemoveFavourite: (id: string) => void;
  onOpenFavourite: (item: FavouriteItem) => void;
  onExplore: () => void;
}) {
  const [filter, setFilter] = useState<'ALL' | 'MUSIC' | 'MOVIE' | 'TV'>('ALL');
  const [query, setQuery] = useState('');

  const filtered = favourites.filter((item) => {
    const matchesCat = filter === 'ALL' || item.mediaCategory === filter;
    const q = query.trim().toLowerCase();
    const matchesQuery =
      !q || item.title.toLowerCase().includes(q) || item.subtitle.toLowerCase().includes(q);
    return matchesCat && matchesQuery;
  });

  return (
    <div className="flex flex-col min-h-full pb-6">
      <div className="flex items-center gap-2 px-3 py-2 sticky top-0 z-20 bg-[#F3F6FB]/90 dark:bg-[#080D18]/90 backdrop-blur-md">
        <button
          type="button"
          onClick={onBack}
          aria-label="Back"
          className="w-11 h-11 rounded-xl flex items-center justify-center hover:bg-slate-200/60 dark:hover:bg-[#162238] text-[#0A1222] dark:text-white cursor-pointer"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <div>
          <h1 className="text-lg font-bold text-[#0A1222] dark:text-white">Favourites</h1>
          <p className="text-[11px] text-[#258BFF] dark:text-[#40D9FF] tabular-nums">
            {favourites.length} saved item{favourites.length === 1 ? '' : 's'}
          </p>
        </div>
      </div>

      <div className="px-4 min-[360px]:px-5 @md:px-7 space-y-3 mt-1">
        <div className="relative">
          <Search className="w-4 h-4 text-[#258BFF] dark:text-[#40D9FF] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search favourites..."
            className="w-full min-h-[44px] pl-10 pr-10 rounded-xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] text-sm text-[#0A1222] dark:text-white placeholder:text-slate-400 focus:outline-none focus:border-[#258BFF]"
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery('')}
              aria-label="Clear search"
              className="w-10 h-10 flex items-center justify-center absolute right-1 top-1/2 -translate-y-1/2 text-slate-400 cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </div>

        <div className="flex gap-1.5 overflow-x-auto pb-1 preview-scroll">
          {(
            [
              ['ALL', 'All'],
              ['MUSIC', 'Songs'],
              ['MOVIE', 'Movies'],
              ['TV', 'TV Shows'],
            ] as const
          ).map(([key, label]) => {
            const active = filter === key;
            return (
              <button
                key={key}
                type="button"
                onClick={() => setFilter(key)}
                className={`min-h-[40px] px-3.5 rounded-xl border text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer transition-colors ${
                  active
                    ? 'bg-[#258BFF] border-[#258BFF] text-white'
                    : 'bg-white dark:bg-[#101829] border-[#CFDBEE] dark:border-[#23324F] text-slate-600 dark:text-[#9AA8C7]'
                }`}
              >
                {label}
              </button>
            );
          })}
        </div>
      </div>

      {filtered.length === 0 ? (
        <EmptyStateView
          icon={<Heart className="w-7 h-7" />}
          title={query ? 'No Matching Favourites' : 'No Favourites Saved'}
          subtitle={
            query
              ? `No saved favourites match "${query}".`
              : 'Tap the heart icon on any song, movie, or TV show to save it here.'
          }
          actionLabel={query ? 'Clear Search' : 'Explore Media'}
          onAction={() => (query ? setQuery('') : onExplore())}
        />
      ) : (
        <div className="px-4 min-[360px]:px-5 @md:px-7 mt-3 space-y-2.5 @md:grid @md:grid-cols-2 @md:gap-3 @md:space-y-0">
          {filtered.map((item) => (
            <MediaRowCard
              key={item.id}
              title={item.title}
              subtitle={item.subtitle}
              metaLine={[
                item.mediaCategory === 'MUSIC'
                  ? 'Music'
                  : item.mediaCategory === 'TV'
                    ? 'TV Show'
                    : 'Movie',
                item.releaseYear,
              ]
                .filter(Boolean)
                .join(' · ')}
              artworkUrl={item.artworkUrl}
              paletteSeed={item.paletteSeed}
              category={item.mediaCategory}
              isFavourite={true}
              onToggleFavourite={() => onRemoveFavourite(item.id)}
              onClick={() => onOpenFavourite(item)}
            />
          ))}
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 3. SEARCH & EXPLORE SCREEN
 * ========================================================================== */

export function SearchExploreScreen({
  isOnline,
  recentSearches,
  initialQuery = '',
  initialTab = 'MOVIES',
  onBack,
  onSelectMovie,
  onSelectMusicTrack,
  onAddRecentSearch,
  onRemoveRecentSearch,
  onClearRecentSearches,
}: {
  isOnline: boolean;
  recentSearches: string[];
  initialQuery?: string;
  initialTab?: 'MOVIES' | 'TV' | 'MUSIC';
  onBack: () => void;
  onSelectMovie: (movie: MovieMedia) => void;
  onSelectMusicTrack: (track: MusicTrack) => void;
  onAddRecentSearch: (q: string) => void;
  onRemoveRecentSearch: (q: string) => void;
  onClearRecentSearches: () => void;
}) {
  const [query, setQuery] = useState(initialQuery);
  const [tab, setTab] = useState<'MOVIES' | 'TV' | 'MUSIC'>(initialTab);
  const [simulatedSearchState, setSimulatedSearchState] = useState<'normal' | 'loading' | 'error'>(
    'normal'
  );

  useEffect(() => {
    setQuery(initialQuery);
    setTab(initialTab);
  }, [initialQuery, initialTab]);

  const trimmed = query.trim().toLowerCase();
  const isSearching = trimmed.length > 0;

  const searchTokens = trimmed.split(/\s+/).filter(Boolean);

  const matchingMovies = SAMPLE_MOVIES.filter((m) => {
    const matchesCat = tab === 'TV' ? m.mediaCategory === 'TV' : m.mediaCategory === 'MOVIE';
    const haystack = `${m.title} ${m.overview} ${m.genres.join(' ')}`.toLowerCase();
    return matchesCat && searchTokens.every((tok) => haystack.includes(tok));
  });

  const matchingTracks = SAMPLE_MUSIC_TRACKS.filter((t) => {
    const haystack = `${t.title} ${t.artist} ${t.album ?? ''} ${t.genre ?? ''}`.toLowerCase();
    return searchTokens.every((tok) => haystack.includes(tok));
  });

  const hasResults =
    tab === 'MUSIC' ? matchingTracks.length > 0 : matchingMovies.length > 0;

  return (
    <div className="flex flex-col min-h-full pb-8">
      <div className="flex items-center gap-2 px-3 py-2 sticky top-0 z-20 bg-[#F3F6FB]/90 dark:bg-[#080D18]/90 backdrop-blur-md">
        <button
          type="button"
          onClick={onBack}
          aria-label="Back"
          className="w-11 h-11 rounded-xl flex items-center justify-center hover:bg-slate-200/60 dark:hover:bg-[#162238] text-[#0A1222] dark:text-white cursor-pointer"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="text-lg font-bold text-[#0A1222] dark:text-white">Search & Explore</h1>
      </div>

      {!isOnline && <OfflineBanner />}

      <div className="px-4 min-[360px]:px-5 @md:px-7 space-y-3 mt-1">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (query.trim()) onAddRecentSearch(query.trim());
          }}
          className="relative"
        >
          <Search className="w-4 h-4 text-[#258BFF] dark:text-[#40D9FF] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={query}
            onChange={(e) => {
              setQuery(e.target.value);
              setSimulatedSearchState('normal');
            }}
            placeholder={
              tab === 'MOVIES'
                ? 'Search movies by title...'
                : tab === 'TV'
                  ? 'Search TV shows...'
                  : 'Search songs or artists...'
            }
            className="w-full min-h-[44px] pl-10 pr-10 rounded-xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] text-sm text-[#0A1222] dark:text-white placeholder:text-slate-400 focus:outline-none focus:border-[#258BFF]"
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery('')}
              aria-label="Clear search"
              className="w-10 h-10 flex items-center justify-center absolute right-1 top-1/2 -translate-y-1/2 text-slate-400 cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </form>

        <div className="grid grid-cols-3 gap-1 p-1 rounded-xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F]">
          {(
            [
              ['MOVIES', 'Movies'],
              ['TV', 'TV Shows'],
              ['MUSIC', 'Music'],
            ] as const
          ).map(([key, label]) => {
            const active = tab === key;
            return (
              <button
                key={key}
                type="button"
                onClick={() => setTab(key)}
                className={`min-h-[40px] rounded-lg text-xs font-semibold cursor-pointer transition-colors ${
                  active
                    ? 'bg-[#258BFF] text-white'
                    : 'text-slate-600 dark:text-[#9AA8C7]'
                }`}
              >
                {label}
              </button>
            );
          })}
        </div>
      </div>

      <div className="px-4 min-[360px]:px-5 @md:px-7 mt-4 space-y-5">
        {!isSearching && recentSearches.length > 0 && (
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-bold text-[#0A1222] dark:text-white">Recent Searches</h2>
              <button
                type="button"
                onClick={onClearRecentSearches}
                className="text-xs font-semibold text-[#258BFF] cursor-pointer"
              >
                Clear
              </button>
            </div>
            <div className="flex gap-2 overflow-x-auto pb-1 preview-scroll">
              {recentSearches.map((item) => (
                <div
                  key={item}
                  className="inline-flex items-center rounded-xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] pl-3 pr-1 min-h-[38px] shrink-0"
                >
                  <button
                    type="button"
                    onClick={() => {
                      const qLower = item.trim().toLowerCase();
                      const matchesTrack = SAMPLE_MUSIC_TRACKS.some((t) =>
                        `${t.title} ${t.artist}`.toLowerCase().includes(qLower)
                      );
                      const matchesMovie = SAMPLE_MOVIES.some((m) =>
                        m.title.toLowerCase().includes(qLower)
                      );
                      if (matchesTrack && !matchesMovie) {
                        setTab('MUSIC');
                      }
                      setQuery(item);
                    }}
                    className="text-xs font-medium text-[#0A1222] dark:text-white cursor-pointer pr-1.5"
                  >
                    {item}
                  </button>
                  <button
                    type="button"
                    onClick={() => onRemoveRecentSearch(item)}
                    aria-label={`Remove ${item}`}
                    className="w-7 h-7 flex items-center justify-center text-slate-400 hover:text-[#FF5A67] cursor-pointer"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>
              ))}
            </div>
          </div>
        )}

        {simulatedSearchState === 'loading' ? (
          <LoadingStateView message="Searching catalog..." />
        ) : simulatedSearchState === 'error' ? (
          <ErrorStateView
            message="Search request failed. Check connectivity and try again."
            onRetry={() => setSimulatedSearchState('normal')}
          />
        ) : isSearching ? (
          hasResults ? (
            <div className="space-y-2.5 @md:grid @md:grid-cols-2 @md:gap-3 @md:space-y-0">
              {tab === 'MUSIC'
                ? matchingTracks.map((track) => (
                    <MediaRowCard
                      key={track.id}
                      title={track.title}
                      subtitle={track.artist}
                      metaLine={[track.album, track.genre].filter(Boolean).join(' · ')}
                      artworkUrl={track.artworkUrl}
                      paletteSeed={track.paletteSeed}
                      category="MUSIC"
                      onClick={() => {
                        onAddRecentSearch(track.title);
                        onSelectMusicTrack(track);
                      }}
                    />
                  ))
                : matchingMovies.map((movie) => (
                    <MediaRowCard
                      key={movie.tmdbId}
                      title={movie.title}
                      subtitle={movie.overview}
                      metaLine={`${movie.releaseYear} · ★ ${movie.voteAverage.toFixed(1)}`}
                      artworkUrl={movie.posterUrl}
                      paletteSeed={movie.paletteSeed}
                      category={movie.mediaCategory}
                      onClick={() => {
                        onAddRecentSearch(movie.title);
                        onSelectMovie(movie);
                      }}
                    />
                  ))}
            </div>
          ) : (
            <EmptyStateView
              icon={<SearchX className="w-7 h-7" />}
              title="No Results"
              subtitle={`No sample ${tab.toLowerCase()} matched "${query}". Try "Orbital", "Midnight", or "Harbor".`}
              actionLabel="Clear Search"
              onAction={() => setQuery('')}
            />
          )
        ) : tab === 'MUSIC' ? (
          <>
            <div className="space-y-2.5">
              <h2 className="text-base font-bold text-[#0A1222] dark:text-white">
                Discover Music
              </h2>
              <div className="flex flex-wrap gap-2">
                {['Midnight', 'Synthwave', 'Solar', 'Velvet', 'Acoustic'].map((topic) => (
                  <button
                    key={topic}
                    type="button"
                    onClick={() => {
                      setTab('MUSIC');
                      setQuery(topic);
                      onAddRecentSearch(topic);
                    }}
                    className="px-3 min-h-[36px] rounded-xl bg-white dark:bg-[#101829] border border-[#258BFF]/40 text-xs font-medium text-[#0A1222] dark:text-white hover:border-[#258BFF] transition-colors cursor-pointer"
                  >
                    {topic}
                  </button>
                ))}
              </div>
            </div>

            <div className="space-y-2.5">
              <h2 className="text-base font-bold text-[#0A1222] dark:text-white">
                Popular Songs · Sample Catalog
              </h2>
              <div className="space-y-2 @md:grid @md:grid-cols-2 @md:gap-3 @md:space-y-0">
                {SAMPLE_MUSIC_TRACKS.map((track) => (
                  <MediaRowCard
                    key={track.id}
                    title={track.title}
                    subtitle={track.artist}
                    metaLine={`${track.genre} · Sample Preview`}
                    artworkUrl={track.artworkUrl}
                    paletteSeed={track.paletteSeed}
                    category="MUSIC"
                    onClick={() => onSelectMusicTrack(track)}
                  />
                ))}
              </div>
            </div>
          </>
        ) : (
          <div className="space-y-2.5">
            <h2 className="text-base font-bold text-[#0A1222] dark:text-white">
              {tab === 'TV' ? 'Trending TV Shows · Sample Catalog' : 'Trending Now · Sample Catalog'}
            </h2>
            <div className="flex gap-3 overflow-x-auto pb-1 preview-scroll">
              {SAMPLE_MOVIES.filter((m) =>
                tab === 'TV' ? m.mediaCategory === 'TV' : m.mediaCategory === 'MOVIE'
              ).map((movie) => (
                <button
                  key={movie.tmdbId}
                  type="button"
                  onClick={() => onSelectMovie(movie)}
                  className="w-32 shrink-0 rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-2 text-left hover:border-[#258BFF] transition-colors cursor-pointer"
                >
                  <div className="relative">
                    <MediaArtwork
                      imageUrl={movie.posterUrl}
                      paletteSeed={movie.paletteSeed}
                      category={movie.mediaCategory}
                      title={movie.title}
                      className="w-full h-40 rounded-xl"
                    />
                    <span className="absolute top-1.5 right-1.5 bg-[#080D18]/85 text-white text-[10px] font-bold px-1.5 py-0.5 rounded-md inline-flex items-center gap-0.5 tabular-nums">
                      <Star className="w-2.5 h-2.5 fill-[#FFB020] text-[#FFB020]" />
                      {movie.voteAverage.toFixed(1)}
                    </span>
                  </div>
                  <p className="text-xs font-semibold text-[#0A1222] dark:text-white truncate mt-2">
                    {movie.title}
                  </p>
                  <p className="text-[11px] text-[#258BFF] dark:text-[#40D9FF]">
                    {movie.releaseYear}
                  </p>
                </button>
              ))}
            </div>
          </div>
        )}

        {tab !== 'MUSIC' && <TmdbAttributionFooter />}
      </div>
    </div>
  );
}

/* ============================================================================
 * 4. PROFILE SCREEN
 * ========================================================================== */

export function ProfileScreen({
  user,
  discoveriesCount,
  favouritesCount,
  onNavigate,
  onSignIn,
  onSignOut,
  onToggleCloudSync,
}: {
  user: UserProfile;
  discoveriesCount: number;
  favouritesCount: number;
  onNavigate: (route: PreviewRoute) => void;
  onSignIn: (displayName: string, email: string) => void;
  onSignOut: () => void;
  onToggleCloudSync: (enabled: boolean) => void;
}) {
  const [authTab, setAuthTab] = useState<'signin' | 'register'>('signin');
  const [displayName, setDisplayName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [feedback, setFeedback] = useState<string | null>(null);

  const handleAuthSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!email.trim() || !password.trim()) {
      setFeedback('Enter an email and password to preview signed-in state.');
      return;
    }
    setFeedback(null);
    const chosenName =
      authTab === 'register' && displayName.trim()
        ? displayName.trim()
        : email.split('@')[0] || 'SoundScene User';
    onSignIn(chosenName, email.trim());
  };

  return (
    <div className="px-4 min-[360px]:px-5 @md:px-7 py-4 space-y-4 pb-8">
      <div>
        <h1 className="text-2xl font-bold text-[#0A1222] dark:text-white">Profile</h1>
        <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">
          Your account, library stats, and cloud sync
        </p>
      </div>

      {/* User Card */}
      <div className="rounded-2xl bg-white dark:bg-[#101829] border border-[#258BFF]/25 p-5 space-y-4">
        <div className="flex items-center gap-3.5">
          <div className="w-14 h-14 rounded-full bg-gradient-to-br from-[#258BFF]/30 to-[#40D9FF]/20 border border-[#258BFF]/60 flex items-center justify-center text-xl font-bold text-[#0A1222] dark:text-white shrink-0">
            {!user.isGuest && user.displayName ? (
              user.displayName.charAt(0).toUpperCase()
            ) : (
              <User className="w-7 h-7 text-[#258BFF] dark:text-[#40D9FF]" />
            )}
          </div>
          <div className="min-w-0 flex-1">
            <h2 className="text-lg font-bold text-[#0A1222] dark:text-white truncate">
              {user.displayName}
            </h2>
            <p className="text-xs text-[#258BFF] dark:text-[#40D9FF] truncate">
              {user.isGuest ? 'Guest Mode · Local Storage' : user.email}
            </p>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-3">
          <div className="rounded-xl bg-[#F3F6FB] dark:bg-[#162238] border border-[#CFDBEE] dark:border-[#23324F] p-3">
            <p className="text-xl font-bold text-[#0A1222] dark:text-white tabular-nums">
              {discoveriesCount}
            </p>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">Discoveries</p>
          </div>
          <div className="rounded-xl bg-[#F3F6FB] dark:bg-[#162238] border border-[#CFDBEE] dark:border-[#23324F] p-3">
            <p className="text-xl font-bold text-[#0A1222] dark:text-white tabular-nums">
              {favouritesCount}
            </p>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">Favourites</p>
          </div>
        </div>
      </div>

      {/* Quick Shortcuts */}
      <div className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] divide-y divide-[#CFDBEE]/60 dark:divide-[#23324F]/60 overflow-hidden">
        <button
          type="button"
          onClick={() => onNavigate('favourites')}
          className="w-full px-4 py-3.5 flex items-center gap-3 text-left hover:bg-slate-50 dark:hover:bg-[#162238] transition-colors cursor-pointer"
        >
          <div className="w-9 h-9 rounded-xl bg-[#FF5A67]/15 text-[#FF5A67] flex items-center justify-center shrink-0">
            <Heart className="w-4 h-4 fill-[#FF5A67]" />
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-sm font-semibold text-[#0A1222] dark:text-white">
              Saved Favourites
            </p>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7] tabular-nums">
              {favouritesCount} saved songs, movies & shows
            </p>
          </div>
          <ChevronRight className="w-4 h-4 text-slate-400" />
        </button>

        <button
          type="button"
          onClick={() => onNavigate('settings')}
          className="w-full px-4 py-3.5 flex items-center gap-3 text-left hover:bg-slate-50 dark:hover:bg-[#162238] transition-colors cursor-pointer"
        >
          <div className="w-9 h-9 rounded-xl bg-[#258BFF]/15 text-[#258BFF] flex items-center justify-center shrink-0">
            <Settings className="w-4 h-4" />
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-sm font-semibold text-[#0A1222] dark:text-white">
              Settings & Permissions
            </p>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">
              Theme, notifications, permissions & legal info
            </p>
          </div>
          <ChevronRight className="w-4 h-4 text-slate-400" />
        </button>
      </div>

      {/* Account & Sync */}
      {!user.isGuest ? (
        <div className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-4 space-y-4">
          <div className="flex items-center justify-between gap-3">
            <div className="flex items-center gap-3 min-w-0">
              <div className="w-9 h-9 rounded-xl bg-[#40D9FF]/15 text-[#258BFF] dark:text-[#40D9FF] flex items-center justify-center shrink-0">
                <Cloud className="w-4 h-4" />
              </div>
              <div className="min-w-0">
                <p className="text-sm font-semibold text-[#0A1222] dark:text-white">
                  Firestore Cloud Sync
                </p>
                <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">
                  Sync discoveries & favourites across devices
                </p>
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={user.cloudSyncEnabled}
              onClick={() => onToggleCloudSync(!user.cloudSyncEnabled)}
              className={`w-12 h-7 rounded-full transition-colors p-1 shrink-0 cursor-pointer ${
                user.cloudSyncEnabled ? 'bg-[#258BFF]' : 'bg-slate-300 dark:bg-[#23324F]'
              }`}
            >
              <span
                className={`block w-5 h-5 rounded-full bg-white transition-transform ${
                  user.cloudSyncEnabled ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>

          <button
            type="button"
            onClick={onSignOut}
            className="w-full min-h-[44px] rounded-xl border border-[#FF5A67]/40 text-[#FF5A67] text-xs font-semibold inline-flex items-center justify-center gap-2 cursor-pointer"
          >
            <LogOut className="w-4 h-4" />
            <span>Sign Out</span>
          </button>
        </div>
      ) : (
        <form
          onSubmit={handleAuthSubmit}
          className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-4 space-y-3"
        >
          <h3 className="text-sm font-bold text-[#0A1222] dark:text-white">
            Optional Account & Cloud Sync
          </h3>
          <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
            Guest Mode stores everything locally. Sign in to preview Firestore sync UI.
          </p>

          <div className="grid grid-cols-2 gap-1 p-1 rounded-xl bg-[#F3F6FB] dark:bg-[#162238] border border-[#CFDBEE] dark:border-[#23324F]">
            <button
              type="button"
              onClick={() => setAuthTab('signin')}
              className={`min-h-[38px] rounded-lg text-xs font-semibold cursor-pointer ${
                authTab === 'signin'
                  ? 'bg-[#258BFF] text-white'
                  : 'text-slate-600 dark:text-[#9AA8C7]'
              }`}
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => setAuthTab('register')}
              className={`min-h-[38px] rounded-lg text-xs font-semibold cursor-pointer ${
                authTab === 'register'
                  ? 'bg-[#258BFF] text-white'
                  : 'text-slate-600 dark:text-[#9AA8C7]'
              }`}
            >
              Create Account
            </button>
          </div>

          {authTab === 'register' && (
            <input
              type="text"
              value={displayName}
              onChange={(e) => setDisplayName(e.target.value)}
              placeholder="Display Name"
              className="w-full min-h-[42px] px-3.5 rounded-xl bg-[#F3F6FB] dark:bg-[#162238] border border-[#CFDBEE] dark:border-[#23324F] text-sm text-[#0A1222] dark:text-white focus:outline-none focus:border-[#258BFF]"
            />
          )}

          <input
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="Email"
            className="w-full min-h-[42px] px-3.5 rounded-xl bg-[#F3F6FB] dark:bg-[#162238] border border-[#CFDBEE] dark:border-[#23324F] text-sm text-[#0A1222] dark:text-white focus:outline-none focus:border-[#258BFF]"
          />
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="Password"
            className="w-full min-h-[42px] px-3.5 rounded-xl bg-[#F3F6FB] dark:bg-[#162238] border border-[#CFDBEE] dark:border-[#23324F] text-sm text-[#0A1222] dark:text-white focus:outline-none focus:border-[#258BFF]"
          />

          {feedback && <p className="text-xs text-[#FF5A67]">{feedback}</p>}

          <button
            type="submit"
            className="w-full min-h-[46px] rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-xs font-semibold cursor-pointer"
          >
            {authTab === 'signin' ? 'Sign In (Preview)' : 'Create Account (Preview)'}
          </button>

          <button
            type="button"
            onClick={() => onSignIn('Alex Rivera', 'alex@example.com')}
            className="w-full min-h-[44px] rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white cursor-pointer"
          >
            Continue with Sample Google Account
          </button>
        </form>
      )}
    </div>
  );
}

/* ============================================================================
 * 5. SETTINGS SCREEN
 * ========================================================================== */

export function SettingsScreen({
  settings,
  onBack,
  onChangeTheme,
  onToggleNotifications,
  onToggleMicPermission,
  onToggleCameraPermission,
  onManageAccount,
  onClearAllHistory,
}: {
  settings: UserSettings;
  onBack: () => void;
  onChangeTheme: (mode: ThemeMode) => void;
  onToggleNotifications: (enabled: boolean) => void;
  onToggleMicPermission: () => void;
  onToggleCameraPermission: () => void;
  onManageAccount: () => void;
  onClearAllHistory: () => void;
}) {
  const [infoModal, setInfoModal] = useState<null | { title: string; body: string }>(null);

  return (
    <div className="flex flex-col min-h-full pb-8">
      <div className="flex items-center gap-2 px-3 py-2 sticky top-0 z-20 bg-[#F3F6FB]/90 dark:bg-[#080D18]/90 backdrop-blur-md">
        <button
          type="button"
          onClick={onBack}
          aria-label="Back"
          className="w-11 h-11 rounded-xl flex items-center justify-center hover:bg-slate-200/60 dark:hover:bg-[#162238] text-[#0A1222] dark:text-white cursor-pointer"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="text-lg font-bold text-[#0A1222] dark:text-white">Settings</h1>
      </div>

      <div className="px-4 min-[360px]:px-5 @md:px-7 space-y-4 mt-1">
        {/* Appearance */}
        <section className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-4 space-y-3">
          <h2 className="text-xs font-bold text-[#258BFF] dark:text-[#40D9FF]">Appearance</h2>
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-xl bg-[#258BFF]/15 text-[#258BFF] flex items-center justify-center shrink-0">
              <Palette className="w-4 h-4" />
            </div>
            <div>
              <p className="text-sm font-semibold text-[#0A1222] dark:text-white">Theme</p>
              <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">
                Applies live to the preview interface
              </p>
            </div>
          </div>
          <div className="grid grid-cols-3 gap-1.5">
            {(
              [
                ['DARK', 'Dark'],
                ['LIGHT', 'Light'],
                ['SYSTEM', 'System'],
              ] as const
            ).map(([mode, label]) => {
              const active = settings.themeMode === mode;
              return (
                <button
                  key={mode}
                  type="button"
                  onClick={() => onChangeTheme(mode)}
                  className={`min-h-[40px] rounded-xl border text-xs font-semibold cursor-pointer transition-colors ${
                    active
                      ? 'bg-[#258BFF] border-[#258BFF] text-white'
                      : 'bg-[#F3F6FB] dark:bg-[#162238] border-[#CFDBEE] dark:border-[#23324F] text-slate-600 dark:text-[#9AA8C7]'
                  }`}
                >
                  {label}
                </button>
              );
            })}
          </div>
        </section>

        {/* Preferences */}
        <section className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-4 space-y-3">
          <h2 className="text-xs font-bold text-[#258BFF] dark:text-[#40D9FF]">Preferences</h2>
          <div className="flex items-center justify-between gap-3">
            <div>
              <p className="text-sm font-semibold text-[#0A1222] dark:text-white">Notifications</p>
              <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">
                Recognition updates and alerts
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={settings.notificationsEnabled}
              onClick={() => onToggleNotifications(!settings.notificationsEnabled)}
              className={`w-12 h-7 rounded-full transition-colors p-1 shrink-0 cursor-pointer ${
                settings.notificationsEnabled ? 'bg-[#258BFF]' : 'bg-slate-300 dark:bg-[#23324F]'
              }`}
            >
              <span
                className={`block w-5 h-5 rounded-full bg-white transition-transform ${
                  settings.notificationsEnabled ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>
        </section>

        {/* Device Permissions */}
        <section className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-4 space-y-3">
          <h2 className="text-xs font-bold text-[#258BFF] dark:text-[#40D9FF]">
            Device Permissions (Preview Simulation)
          </h2>

          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-9 h-9 rounded-xl bg-[#258BFF]/15 text-[#258BFF] flex items-center justify-center shrink-0">
                <Mic className="w-4 h-4" />
              </div>
              <div className="min-w-0">
                <p className="text-sm font-semibold text-[#0A1222] dark:text-white">Microphone</p>
                <p
                  className={`text-xs font-medium ${
                    settings.micGranted ? 'text-[#2ED573]' : 'text-[#FF5A67]'
                  }`}
                >
                  {settings.micGranted ? 'Granted' : 'Not Granted'}
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={onToggleMicPermission}
              className="min-h-[40px] px-3 rounded-xl text-xs font-semibold text-[#258BFF] hover:bg-[#258BFF]/10 cursor-pointer"
            >
              {settings.micGranted ? 'Revoke' : 'Grant'}
            </button>
          </div>

          <div className="border-t border-[#CFDBEE]/50 dark:border-[#23324F]/50 pt-3 flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-9 h-9 rounded-xl bg-[#258BFF]/15 text-[#258BFF] flex items-center justify-center shrink-0">
                <Camera className="w-4 h-4" />
              </div>
              <div className="min-w-0">
                <p className="text-sm font-semibold text-[#0A1222] dark:text-white">Camera</p>
                <p
                  className={`text-xs font-medium ${
                    settings.cameraGranted ? 'text-[#2ED573]' : 'text-[#FF5A67]'
                  }`}
                >
                  {settings.cameraGranted ? 'Granted' : 'Not Granted'}
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={onToggleCameraPermission}
              className="min-h-[40px] px-3 rounded-xl text-xs font-semibold text-[#258BFF] hover:bg-[#258BFF]/10 cursor-pointer"
            >
              {settings.cameraGranted ? 'Revoke' : 'Grant'}
            </button>
          </div>
        </section>

        {/* Data & Legal */}
        <section className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] divide-y divide-[#CFDBEE]/60 dark:divide-[#23324F]/60 overflow-hidden">
          <SettingsRow
            icon={<User className="w-4 h-4 text-[#258BFF]" />}
            title="Account Management"
            subtitle="Sign in, manage guest mode, or toggle Cloud Sync"
            onClick={onManageAccount}
          />
          <SettingsRow
            icon={<Trash2 className="w-4 h-4 text-[#FF5A67]" />}
            title="Clear Discovery History"
            subtitle="Remove all locally saved music and movie records"
            onClick={onClearAllHistory}
          />
          <SettingsRow
            icon={<Shield className="w-4 h-4 text-[#258BFF]" />}
            title="Privacy Policy"
            subtitle="How audio clips and scene frames are handled"
            onClick={() =>
              setInfoModal({
                title: 'Privacy Policy',
                body: 'SoundScene requests microphone and camera access only when you initiate recognition. Audio clips and scene frames are sent over HTTPS solely for identification and are not stored as personal recordings.',
              })
            }
          />
          <SettingsRow
            icon={<FileText className="w-4 h-4 text-[#258BFF]" />}
            title="Terms & Conditions"
            subtitle="Usage terms, TMDB & recognition attribution"
            onClick={() =>
              setInfoModal({
                title: 'Terms & Conditions',
                body: 'Movie and TV metadata is powered by TMDB (not endorsed or certified by TMDB). Audio music recognition uses SoundScene’s independent backend acoustic fingerprinting service.',
              })
            }
          />
          <SettingsRow
            icon={<HelpCircle className="w-4 h-4 text-[#258BFF]" />}
            title="Help & Support"
            subtitle="Troubleshooting recognition and permissions"
            onClick={() =>
              setInfoModal({
                title: 'Help & Support',
                body: 'Hold your microphone near speakers for music recognition, or capture 1–4 clear frames showing actors or iconic scenery for visual movie identification.',
              })
            }
          />
          <SettingsRow
            icon={<Info className="w-4 h-4 text-[#258BFF]" />}
            title="About SoundScene"
            subtitle="Native Kotlin Jetpack Compose Android App"
            onClick={() =>
              setInfoModal({
                title: 'About SoundScene',
                body: 'Discover What You’re Hearing. Identify What You’re Watching. Built natively for Android with Kotlin, Jetpack Compose, Material 3, CameraX, Room, Hilt, Firebase, TMDB, backend audio fingerprinting, and Gemini.',
              })
            }
          />
        </section>
      </div>

      {infoModal && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4 min-[360px]:p-5">
          <div className="w-full max-w-xs max-h-[85dvh] overflow-y-auto rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-5 space-y-3">
            <h3 className="text-base font-bold text-[#0A1222] dark:text-white">
              {infoModal.title}
            </h3>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
              {infoModal.body}
            </p>
            <button
              type="button"
              onClick={() => setInfoModal(null)}
              className="w-full min-h-[44px] rounded-xl bg-[#258BFF] text-white text-xs font-semibold cursor-pointer"
            >
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

function SettingsRow({
  icon,
  title,
  subtitle,
  onClick,
}: {
  icon: React.ReactNode;
  title: string;
  subtitle: string;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="w-full px-4 py-3.5 flex items-center gap-3 text-left hover:bg-slate-50 dark:hover:bg-[#162238] transition-colors cursor-pointer"
    >
      <div className="w-9 h-9 rounded-xl bg-[#258BFF]/12 flex items-center justify-center shrink-0">
        {icon}
      </div>
      <div className="flex-1 min-w-0">
        <p className="text-sm font-semibold text-[#0A1222] dark:text-white">{title}</p>
        <p className="text-xs text-slate-600 dark:text-[#9AA8C7] truncate">{subtitle}</p>
      </div>
      <ChevronRight className="w-4 h-4 text-slate-400 shrink-0" />
    </button>
  );
}
