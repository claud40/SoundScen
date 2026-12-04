import React, { useState } from 'react';
import {
  ArrowLeft,
  ExternalLink,
  Film,
  Heart,
  Info,
  PlayCircle,
  RefreshCw,
  Search,
  Share2,
  Star,
} from 'lucide-react';
import { SAMPLE_MOVIES } from '../../data/sampleCatalog';
import { DownloadMediaQuery, VidMatePreviewScenario } from '../../downloads/downloadIntegration';
import { MovieMedia, MovieRecognitionResult, MusicTrack } from '../../types/soundscene';
import {
  ConfidenceLine,
  EmptyStateView,
  MediaArtwork,
  TmdbAttributionFooter,
} from '../BrandVisuals';
import { MovieWatchCard, MusicListenCard } from '../ContentDiscoveryCards';
import { VidMateDownloadCard } from '../VidMateDownloadCard';

interface VidMateFlowProps {
  isOnline: boolean;
  vidMateScenario: VidMatePreviewScenario;
  onVidMateScenarioChange: (scenario: VidMatePreviewScenario) => void;
  onLaunchVidMate: (query: DownloadMediaQuery) => void;
  onInstallVidMate: (url: string) => void;
}

interface MusicResultScreenProps extends VidMateFlowProps {
  track: MusicTrack | null;
  isFavourite: boolean;
  onBack: () => void;
  onRetry: () => void;
  onSearchTrack: (query: string) => void;
  onToggleFavourite: () => void;
  onShare: (message: string) => void;
  onOpenExternal: (label: string, url: string) => void;
}

export function MusicResultScreen({
  track,
  isFavourite,
  isOnline,
  vidMateScenario,
  onVidMateScenarioChange,
  onLaunchVidMate,
  onInstallVidMate,
  onBack,
  onRetry,
  onSearchTrack,
  onToggleFavourite,
  onShare,
  onOpenExternal,
}: MusicResultScreenProps) {
  const [showDetails, setShowDetails] = useState(false);

  if (!track) {
    return (
      <div className="p-5">
        <EmptyStateView
          icon={<Info className="w-7 h-7" />}
          title="Track Not Available"
          subtitle="This track record was removed from local history."
          actionLabel="Identify Music"
          onAction={onRetry}
        />
      </div>
    );
  }

  return (
    <div className="flex flex-col pb-8">
      <div className="flex items-center gap-2 px-3 py-2 sticky top-0 z-20 bg-[#F3F6FB]/90 dark:bg-[#080D18]/90 backdrop-blur-md">
        <button
          type="button"
          onClick={onBack}
          aria-label="Back"
          className="w-11 h-11 rounded-xl flex items-center justify-center hover:bg-slate-200/60 dark:hover:bg-[#162238] text-[#0A1222] dark:text-white cursor-pointer"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="text-base font-bold text-[#0A1222] dark:text-white">Song Match</h1>
      </div>

      {/* Album Artwork Hero */}
      <div className="py-4 px-4 min-[360px]:px-5 @md:px-7 flex justify-center bg-[radial-gradient(circle_at_center,rgba(37,139,255,0.22),transparent_68%)]">
        <MediaArtwork
          imageUrl={track.artworkUrl}
          paletteSeed={track.paletteSeed}
          category="MUSIC"
          title={track.title}
          className="w-44 h-44 min-[360px]:w-52 min-[360px]:h-52 @md:w-60 @md:h-60 rounded-2xl shadow-[0_18px_40px_rgba(37,139,255,0.25)]"
        />
      </div>

      <div className="px-4 min-[360px]:px-5 @md:px-7 flex flex-col items-center text-center mt-2">
        <ConfidenceLine confidence={track.confidence} isSampleData={track.isSampleData} />

        <h2 className="text-2xl font-bold text-[#0A1222] dark:text-white mt-3 text-balance">
          {track.title}
        </h2>
        <p className="text-base font-semibold text-[#258BFF] dark:text-[#40D9FF] mt-1">
          {track.artist}
        </p>
        {track.album && (
          <p className="text-xs text-slate-600 dark:text-[#9AA8C7] mt-1">Album: {track.album}</p>
        )}

        {(track.releaseDate || track.genre) && (
          <div className="flex items-center justify-center flex-wrap gap-x-2 gap-y-1 text-xs text-slate-500 dark:text-[#9AA8C7] mt-2.5 tabular-nums">
            {track.releaseDate && <span>Released {track.releaseDate}</span>}
            {track.releaseDate && track.genre && <span aria-hidden="true">·</span>}
            {track.genre && <span>{track.genre}</span>}
          </div>
        )}

        {/* Primary Actions */}
        <div className="grid grid-cols-1 min-[340px]:grid-cols-2 gap-2.5 w-full mt-5">
          <button
            type="button"
            onClick={onToggleFavourite}
            className={`min-h-[46px] px-3 rounded-xl text-sm font-semibold text-white inline-flex items-center justify-center gap-2 whitespace-nowrap transition-colors cursor-pointer ${
              isFavourite ? 'bg-[#FF5A67] hover:bg-[#e54956]' : 'bg-[#258BFF] hover:bg-[#1761CC]'
            }`}
          >
            <Heart className={`w-4 h-4 shrink-0 ${isFavourite ? 'fill-white' : ''}`} />
            <span>{isFavourite ? 'Saved' : 'Favourite'}</span>
          </button>

          <button
            type="button"
            onClick={() =>
              onShare(`Discovered on SoundScene: ${track.title} by ${track.artist}`)
            }
            className="min-h-[46px] px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] bg-white dark:bg-[#101829] text-sm font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-2 whitespace-nowrap hover:border-[#258BFF] transition-colors cursor-pointer"
          >
            <Share2 className="w-4 h-4 shrink-0" />
            <span>Share</span>
          </button>
        </div>

        <button
          type="button"
          onClick={() => onSearchTrack(track.title)}
          className="w-full min-h-[44px] mt-2.5 px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] bg-white dark:bg-[#101829] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-2 hover:border-[#258BFF] transition-colors cursor-pointer"
        >
          <Search className="w-4 h-4 shrink-0" />
          <span>Search Song</span>
        </button>

        {/* Listen Section */}
        <div className="w-full mt-4">
          <MusicListenCard
            track={track}
            isOnline={isOnline}
            onOpenExternal={onOpenExternal}
          />
        </div>

        {/* Download with VidMate Section */}
        <div className="w-full mt-3.5">
          <VidMateDownloadCard
            query={{
              title: track.title,
              subtitle: track.artist,
              category: 'MUSIC',
              releaseYear: track.releaseDate?.slice(0, 4),
              externalId: track.id,
            }}
            isOnline={isOnline}
            scenario={vidMateScenario}
            onLaunchVidMate={onLaunchVidMate}
            onInstallVidMate={onInstallVidMate}
            onScenarioChange={onVidMateScenarioChange}
            onReturnToResults={onBack}
          />
        </div>

        {/* External Links */}
        {track.externalLinks.length > 0 && (
          <div className="w-full mt-4 rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-4 text-left space-y-2.5">
            <h3 className="text-sm font-bold text-[#0A1222] dark:text-white">Listen Externally</h3>
            {track.externalLinks.map((link) => (
              <button
                key={link.provider}
                type="button"
                onClick={() => onOpenExternal(link.provider, link.url)}
                className="w-full min-h-[44px] px-4 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white flex items-center justify-between hover:border-[#258BFF] transition-colors cursor-pointer"
              >
                <span>Open in {link.provider}</span>
                <ExternalLink className="w-3.5 h-3.5 text-[#258BFF] dark:text-[#40D9FF]" />
              </button>
            ))}
          </div>
        )}

        {/* Lyrics Card */}
        <div className="w-full mt-3.5 rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-4 text-left">
          <h3 className="text-sm font-bold text-[#0A1222] dark:text-white">Lyrics</h3>
          <p className="text-xs text-slate-600 dark:text-[#9AA8C7] mt-1.5 leading-relaxed">
            {track.lyricsNote}
          </p>
        </div>

        {/* Footer Buttons */}
        <div className="grid grid-cols-1 min-[340px]:grid-cols-2 gap-2.5 w-full mt-4">
          <button
            type="button"
            onClick={() => setShowDetails(true)}
            className="min-h-[44px] px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-1.5 whitespace-nowrap cursor-pointer"
          >
            <Info className="w-4 h-4 shrink-0" />
            <span>Details</span>
          </button>
          <button
            type="button"
            onClick={onRetry}
            className="min-h-[44px] px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-1.5 whitespace-nowrap cursor-pointer"
          >
            <RefreshCw className="w-4 h-4 shrink-0" />
            <span>Identify Again</span>
          </button>
        </div>
      </div>

      {showDetails && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4 min-[360px]:p-5">
          <div className="w-full max-w-xs max-h-[85dvh] overflow-y-auto rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-5 space-y-3">
            <h3 className="text-base font-bold text-[#0A1222] dark:text-white">
              Recognition Details
            </h3>
            <div className="space-y-1.5 text-xs text-slate-600 dark:text-[#9AA8C7]">
              <p>Confidence: {track.confidence}</p>
              <p>
                Source: {track.isSampleData ? 'Preview Sample Catalog' : 'SoundScene Fingerprint'}
              </p>
              {track.isrc && <p className="font-mono">ISRC: {track.isrc}</p>}
              {track.genre && <p>Genre: {track.genre}</p>}
            </div>
            <button
              type="button"
              onClick={() => setShowDetails(false)}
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

interface MovieResultScreenProps extends VidMateFlowProps {
  result: MovieRecognitionResult | null;
  favouriteKeys: Set<string>;
  onBack: () => void;
  onRetry: () => void;
  onOpenMovieDetails: (movie: MovieMedia) => void;
  onToggleFavouriteMovie: (movie: MovieMedia) => void;
  onShare: (message: string) => void;
  onWatchTrailer: (title: string, url: string) => void;
  onOpenWatchUrl: (label: string, url: string) => void;
}

export function MovieResultScreen({
  result,
  favouriteKeys,
  isOnline,
  vidMateScenario,
  onVidMateScenarioChange,
  onLaunchVidMate,
  onInstallVidMate,
  onBack,
  onRetry,
  onOpenMovieDetails,
  onToggleFavouriteMovie,
  onShare,
  onWatchTrailer,
  onOpenWatchUrl,
}: MovieResultScreenProps) {
  if (!result) {
    return (
      <div className="p-5">
        <EmptyStateView
          icon={<Film className="w-7 h-7" />}
          title="No Recognition Result"
          subtitle="Run an audio or visual movie recognition scan to inspect candidate matches."
          actionLabel="Scan Now"
          onAction={onRetry}
        />
      </div>
    );
  }

  const primaryMovie = result.candidates[0]?.media;

  return (
    <div className="flex flex-col pb-8">
      <div className="flex items-center gap-2 px-3 py-2 sticky top-0 z-20 bg-[#F3F6FB]/90 dark:bg-[#080D18]/90 backdrop-blur-md">
        <button
          type="button"
          onClick={onBack}
          aria-label="Back"
          className="w-11 h-11 rounded-xl flex items-center justify-center hover:bg-slate-200/60 dark:hover:bg-[#162238] text-[#0A1222] dark:text-white cursor-pointer"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="text-base font-bold text-[#0A1222] dark:text-white">Recognition Results</h1>
      </div>

      <div className="px-4 @md:px-7 space-y-4">
        {/* Recognition Summary */}
        <div className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-4 space-y-2.5">
          <ConfidenceLine
            confidence={result.overallConfidence}
            isSampleData={result.isSampleData}
          />
          <h2 className="text-sm font-bold text-[#0A1222] dark:text-white">
            {result.method === 'MOVIE_VISUAL'
              ? 'Visual Scene Recognition'
              : 'Audio Dialogue & Score Analysis'}
          </h2>
          <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
            {result.summaryNote}
          </p>
          {result.transcript && (
            <div className="pt-1">
              <p className="text-[11px] font-semibold text-[#258BFF] dark:text-[#40D9FF]">
                Detected Dialogue
              </p>
              <p className="text-xs text-[#0A1222] dark:text-white italic mt-0.5">
                &ldquo;{result.transcript}&rdquo;
              </p>
            </div>
          )}
          {result.detectedClues.length > 0 && (
            <p className="text-[11px] text-slate-600 dark:text-[#9AA8C7]">
              Clues: {result.detectedClues.join(' · ')}
            </p>
          )}
        </div>

        {/* Candidate Matches */}
        {result.candidates.map(({ media, confidence, matchReason }) => {
          const isFav = favouriteKeys.has(`${media.mediaCategory}:${media.tmdbId}`);
          return (
            <div
              key={`${media.mediaCategory}-${media.tmdbId}`}
              className="rounded-2xl bg-white dark:bg-[#101829] border border-[#258BFF]/30 p-4 space-y-3"
            >
              <button
                type="button"
                onClick={() => onOpenMovieDetails(media)}
                className="flex gap-3.5 w-full text-left cursor-pointer"
              >
                <MediaArtwork
                  imageUrl={media.posterUrl}
                  paletteSeed={media.paletteSeed}
                  category={media.mediaCategory}
                  title={media.title}
                  className="w-24 h-36 rounded-xl shadow-md"
                />
                <div className="flex-1 min-w-0 space-y-1.5">
                  <ConfidenceLine confidence={confidence} isSampleData={media.isSampleData} />
                  <h3 className="text-lg font-bold text-[#0A1222] dark:text-white leading-snug">
                    {media.title}
                  </h3>
                  <div className="flex items-center gap-2 text-xs text-slate-600 dark:text-[#9AA8C7] tabular-nums">
                    <span className="font-semibold text-[#258BFF] dark:text-[#40D9FF]">
                      {media.releaseYear}
                    </span>
                    <span aria-hidden="true">·</span>
                    <span className="inline-flex items-center gap-1 font-semibold text-[#0A1222] dark:text-white">
                      <Star className="w-3.5 h-3.5 fill-[#FFB020] text-[#FFB020]" />
                      {media.voteAverage.toFixed(1)}
                    </span>
                  </div>
                  <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">
                    {media.genres.join(' · ')}
                  </p>
                  {media.cast.length > 0 && (
                    <p className="text-xs text-slate-500 dark:text-[#9AA8C7] line-clamp-2">
                      Cast: {media.cast.slice(0, 3).map((c) => c.name).join(', ')}
                    </p>
                  )}
                </div>
              </button>

              <p className="text-xs text-slate-600 dark:text-[#9AA8C7] line-clamp-3 leading-relaxed">
                {media.overview}
              </p>
              <p className="text-xs text-[#0A1222] dark:text-white leading-relaxed">{matchReason}</p>

              <div className="flex flex-wrap min-[360px]:flex-nowrap items-center gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => onToggleFavouriteMovie(media)}
                  className={`flex-1 min-w-[112px] min-h-[44px] px-3 rounded-xl text-xs font-semibold text-white inline-flex items-center justify-center gap-1.5 whitespace-nowrap cursor-pointer ${
                    isFav ? 'bg-[#FF5A67]' : 'bg-[#258BFF]'
                  }`}
                >
                  <Heart className={`w-4 h-4 shrink-0 ${isFav ? 'fill-white' : ''}`} />
                  <span>{isFav ? 'Saved' : 'Favourite'}</span>
                </button>
                {media.trailerUrl && (
                  <button
                    type="button"
                    onClick={() => onWatchTrailer(media.title, media.trailerUrl!)}
                    className="flex-1 min-w-[100px] min-h-[44px] px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-1.5 whitespace-nowrap cursor-pointer"
                  >
                    <PlayCircle className="w-4 h-4 shrink-0" />
                    <span>Trailer</span>
                  </button>
                )}
                <button
                  type="button"
                  onClick={() =>
                    onShare(`Discovered on SoundScene: ${media.title} (${media.releaseYear})`)
                  }
                  aria-label="Share Movie"
                  className="min-w-[44px] min-h-[44px] rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-[#0A1222] dark:text-white flex items-center justify-center shrink-0 cursor-pointer"
                >
                  <Share2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          );
        })}

        {primaryMovie && (
          <MovieWatchCard
            movie={primaryMovie}
            isOnline={isOnline}
            onWatchTrailer={onWatchTrailer}
            onOpenWatchUrl={onOpenWatchUrl}
          />
        )}

        {primaryMovie && (
          <VidMateDownloadCard
            query={{
              title: primaryMovie.title,
              subtitle: primaryMovie.releaseYear,
              category: primaryMovie.mediaCategory,
              releaseYear: primaryMovie.releaseYear,
              externalId: String(primaryMovie.tmdbId),
            }}
            isOnline={isOnline}
            scenario={vidMateScenario}
            onLaunchVidMate={onLaunchVidMate}
            onInstallVidMate={onInstallVidMate}
            onScenarioChange={onVidMateScenarioChange}
            onReturnToResults={onBack}
          />
        )}

        <TmdbAttributionFooter />
      </div>
    </div>
  );
}

interface MovieDetailsScreenProps extends VidMateFlowProps {
  movie: MovieMedia;
  isFavourite: boolean;
  onBack: () => void;
  onToggleFavourite: () => void;
  onShare: (message: string) => void;
  onWatchTrailer: (title: string, url: string) => void;
  onOpenWatchUrl: (label: string, url: string) => void;
  onSelectRecommendation: (movie: MovieMedia) => void;
}

export function MovieDetailsScreen({
  movie,
  isFavourite,
  isOnline,
  vidMateScenario,
  onVidMateScenarioChange,
  onLaunchVidMate,
  onInstallVidMate,
  onBack,
  onToggleFavourite,
  onShare,
  onWatchTrailer,
  onOpenWatchUrl,
  onSelectRecommendation,
}: MovieDetailsScreenProps) {
  const recommendations = SAMPLE_MOVIES.filter((m) => m.tmdbId !== movie.tmdbId);

  return (
    <div className="flex flex-col pb-8">
      {/* Backdrop Hero */}
      <div className="relative h-44 min-[360px]:h-52 @md:h-64 bg-[#101829] overflow-hidden">
        {movie.posterUrl ? (
          <img
            src={movie.posterUrl}
            alt={movie.title}
            referrerPolicy="no-referrer"
            className="w-full h-full object-cover opacity-55"
          />
        ) : (
          <div
            className="w-full h-full"
            style={{
              background: `linear-gradient(135deg, ${movie.paletteSeed[0]}, ${movie.paletteSeed[1]})`,
            }}
          />
        )}
        <div className="absolute inset-0 bg-gradient-to-t from-[#F3F6FB] dark:from-[#080D18] via-black/45 to-black/30" />
        <button
          type="button"
          onClick={onBack}
          aria-label="Back"
          className="absolute top-3 left-3 w-11 h-11 rounded-full bg-black/55 text-white flex items-center justify-center cursor-pointer"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
      </div>

      {/* Poster + Metadata Header */}
      <div className="px-4 min-[360px]:px-5 @md:px-7 -mt-14 min-[360px]:-mt-16 relative z-10 flex gap-3.5 items-end">
        <MediaArtwork
          imageUrl={movie.posterUrl}
          paletteSeed={movie.paletteSeed}
          category={movie.mediaCategory}
          title={movie.title}
          className="w-24 h-36 min-[360px]:w-28 min-[360px]:h-40 @md:w-32 @md:h-48 rounded-2xl shadow-xl"
        />
        <div className="flex-1 min-w-0 pb-1 space-y-1">
          <p className="text-[11px] font-semibold text-[#258BFF] dark:text-[#40D9FF]">
            {movie.mediaCategory === 'TV' ? 'TV Series' : 'Feature Film'}
            {movie.isSampleData ? ' · Sample Preview' : ''}
          </p>
          <h1 className="text-xl font-bold text-[#0A1222] dark:text-white leading-tight">
            {movie.title}
          </h1>
          <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-slate-600 dark:text-[#9AA8C7] tabular-nums">
            <span>{movie.releaseYear}</span>
            {movie.runtimeMinutes && (
              <>
                <span aria-hidden="true">·</span>
                <span>{movie.runtimeMinutes} min</span>
              </>
            )}
            {movie.numberOfSeasons && (
              <>
                <span aria-hidden="true">·</span>
                <span>{movie.numberOfSeasons} seasons</span>
              </>
            )}
            <span aria-hidden="true">·</span>
            <span className="inline-flex items-center gap-1 font-semibold text-[#0A1222] dark:text-white">
              <Star className="w-3.5 h-3.5 fill-[#FFB020] text-[#FFB020]" />
              {movie.voteAverage.toFixed(1)}
            </span>
          </div>
          <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">
            Directed by {movie.director}
          </p>
        </div>
      </div>

      <div className="px-4 min-[360px]:px-5 @md:px-7 mt-4 space-y-4">
        <p className="text-xs font-medium text-slate-600 dark:text-[#9AA8C7]">
          {movie.genres.join(' · ')}
        </p>

        {/* Actions */}
        <div className="flex flex-wrap min-[360px]:flex-nowrap items-center gap-2">
          <button
            type="button"
            onClick={onToggleFavourite}
            className={`flex-1 min-w-[112px] min-h-[46px] px-3 rounded-xl text-xs font-semibold text-white inline-flex items-center justify-center gap-1.5 whitespace-nowrap cursor-pointer ${
              isFavourite ? 'bg-[#FF5A67]' : 'bg-[#258BFF]'
            }`}
          >
            <Heart className={`w-4 h-4 shrink-0 ${isFavourite ? 'fill-white' : ''}`} />
            <span>{isFavourite ? 'Saved' : 'Favourite'}</span>
          </button>
          {movie.trailerUrl && (
            <button
              type="button"
              onClick={() => onWatchTrailer(movie.title, movie.trailerUrl!)}
              className="flex-1 min-w-[100px] min-h-[46px] px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-1.5 whitespace-nowrap cursor-pointer"
            >
              <PlayCircle className="w-4 h-4 shrink-0" />
              <span>Trailer</span>
            </button>
          )}
          <button
            type="button"
            onClick={() =>
              onShare(`Discovered on SoundScene: ${movie.title} (${movie.releaseYear})`)
            }
            aria-label="Share"
            className="min-w-[46px] min-h-[46px] rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-[#0A1222] dark:text-white flex items-center justify-center shrink-0 cursor-pointer"
          >
            <Share2 className="w-4 h-4" />
          </button>
        </div>

        {/* Watch Section */}
        <MovieWatchCard
          movie={movie}
          isOnline={isOnline}
          onWatchTrailer={onWatchTrailer}
          onOpenWatchUrl={onOpenWatchUrl}
        />

        {/* Download with VidMate Section */}
        <VidMateDownloadCard
          query={{
            title: movie.title,
            subtitle: movie.releaseYear,
            category: movie.mediaCategory,
            releaseYear: movie.releaseYear,
            externalId: String(movie.tmdbId),
          }}
          isOnline={isOnline}
          scenario={vidMateScenario}
          onLaunchVidMate={onLaunchVidMate}
          onInstallVidMate={onInstallVidMate}
          onScenarioChange={onVidMateScenarioChange}
          onReturnToResults={onBack}
        />

        {/* Overview */}
        <div className="space-y-1.5">
          <h2 className="text-sm font-bold text-[#0A1222] dark:text-white">Overview</h2>
          <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
            {movie.overview}
          </p>
        </div>

        {/* Cast */}
        <div className="space-y-2">
          <h2 className="text-sm font-bold text-[#0A1222] dark:text-white">Cast</h2>
          <div className="flex gap-2.5 overflow-x-auto pb-1 preview-scroll">
            {movie.cast.map((member) => (
              <div
                key={member.id}
                className="w-28 shrink-0 rounded-xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-2.5"
              >
                <div className="w-10 h-10 rounded-full bg-[#258BFF]/15 text-[#258BFF] dark:text-[#40D9FF] font-bold text-xs flex items-center justify-center mb-2">
                  {member.name
                    .split(' ')
                    .map((n) => n[0])
                    .join('')
                    .slice(0, 2)}
                </div>
                <p className="text-xs font-semibold text-[#0A1222] dark:text-white truncate">
                  {member.name}
                </p>
                <p className="text-[11px] text-slate-600 dark:text-[#9AA8C7] truncate">
                  {member.character}
                </p>
              </div>
            ))}
          </div>
        </div>

        {/* Recommendations */}
        <div className="space-y-2">
          <h2 className="text-sm font-bold text-[#0A1222] dark:text-white">More Like This</h2>
          <div className="flex gap-3 overflow-x-auto pb-1 preview-scroll">
            {recommendations.map((rec) => (
              <button
                key={rec.tmdbId}
                type="button"
                onClick={() => onSelectRecommendation(rec)}
                className="w-28 shrink-0 text-left cursor-pointer"
              >
                <MediaArtwork
                  imageUrl={rec.posterUrl}
                  paletteSeed={rec.paletteSeed}
                  category={rec.mediaCategory}
                  title={rec.title}
                  className="w-28 h-40 rounded-xl"
                />
                <p className="text-xs font-semibold text-[#0A1222] dark:text-white truncate mt-1.5">
                  {rec.title}
                </p>
                <p className="text-[11px] text-slate-600 dark:text-[#9AA8C7]">{rec.releaseYear}</p>
              </button>
            ))}
          </div>
        </div>

        <TmdbAttributionFooter />
      </div>
    </div>
  );
}
