import React, { useEffect, useRef, useState } from 'react';
import {
  ExternalLink,
  Headphones,
  Info,
  Play,
  Square,
  Tv,
} from 'lucide-react';
import {
  discoverMovieContent,
  discoverMusicContent,
  MovieContentDiscovery,
  MusicContentDiscovery,
} from '../discovery/contentDiscovery';
import { MovieMedia, MusicTrack } from '../types/soundscene';

export function MusicListenCard({
  track,
  isOnline,
  onOpenExternal,
}: {
  track: MusicTrack;
  isOnline: boolean;
  onOpenExternal: (provider: string, url: string) => void;
}) {
  const [checking, setChecking] = useState(true);
  const [discovery, setDiscovery] = useState<MusicContentDiscovery | null>(null);
  const [showSourcesModal, setShowSourcesModal] = useState(false);
  const [isPlaying, setIsPlaying] = useState(false);
  const [playbackError, setPlaybackError] = useState<string | null>(null);
  const audioRef = useRef<HTMLAudioElement | null>(null);

  useEffect(() => {
    setChecking(true);
    setPlaybackError(null);
    setIsPlaying(false);
    if (audioRef.current) {
      audioRef.current.pause();
      audioRef.current = null;
    }

    const timer = window.setTimeout(() => {
      setDiscovery(discoverMusicContent(track, isOnline));
      setChecking(false);
    }, 220);

    return () => {
      window.clearTimeout(timer);
      if (audioRef.current) {
        audioRef.current.pause();
        audioRef.current = null;
      }
    };
  }, [track, isOnline]);

  const streamSources = discovery?.sources.filter((s) => s.kind === 'STREAM') ?? [];
  const hasPreview = Boolean(discovery?.previewUrl);
  const canListen = hasPreview || streamSources.length > 0;

  const handleTogglePlay = () => {
    if (!discovery?.previewUrl) {
      if (streamSources.length > 0) {
        setShowSourcesModal(true);
      }
      return;
    }

    if (isPlaying && audioRef.current) {
      audioRef.current.pause();
      setIsPlaying(false);
      return;
    }

    const audio = new Audio(discovery.previewUrl);
    audioRef.current = audio;
    setPlaybackError(null);
    audio.onended = () => setIsPlaying(false);
    audio.onerror = () => {
      setIsPlaying(false);
      setPlaybackError('Audio preview stream failed to load. Open a supported streaming source.');
    };
    audio
      .play()
      .then(() => setIsPlaying(true))
      .catch(() => {
        setIsPlaying(false);
        setPlaybackError('Browser blocked playback or stream was unavailable.');
      });
  };

  return (
    <>
      <div className="w-full rounded-2xl bg-white dark:bg-[#101829] border border-[#258BFF]/35 p-4 text-left space-y-3">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Headphones className="w-4 h-4 text-[#258BFF] dark:text-[#40D9FF]" />
            <h3 className="text-sm font-bold text-[#0A1222] dark:text-white">Listen</h3>
          </div>
          {checking && (
            <span className="w-4 h-4 rounded-full border-2 border-[#258BFF]/30 border-t-[#258BFF] animate-spin" />
          )}
        </div>

        <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
          {checking
            ? 'Checking supported playback & streaming sources…'
            : discovery?.availabilityNote}
        </p>

        {playbackError && <p className="text-xs text-[#FFB020]">{playbackError}</p>}

        <div className="flex flex-wrap min-[340px]:flex-nowrap gap-2">
          <button
            type="button"
            disabled={checking || !canListen}
            onClick={handleTogglePlay}
            className={`flex-1 min-h-[46px] px-3 rounded-xl text-xs font-semibold text-white inline-flex items-center justify-center gap-2 transition-colors ${
              checking || !canListen
                ? 'bg-slate-400 dark:bg-[#1E2A42] text-slate-200 cursor-not-allowed'
                : isPlaying
                  ? 'bg-[#FF5A67] hover:bg-[#e54956] cursor-pointer'
                  : 'bg-[#258BFF] hover:bg-[#1761CC] cursor-pointer'
            }`}
          >
            {isPlaying ? <Square className="w-4 h-4" /> : <Play className="w-4 h-4" />}
            <span>{isPlaying ? 'Stop Preview' : canListen ? 'Listen' : 'Unavailable'}</span>
          </button>

          {streamSources.length > 0 && (
            <button
              type="button"
              onClick={() => setShowSourcesModal(true)}
              className="min-h-[46px] px-3.5 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white hover:border-[#258BFF] transition-colors cursor-pointer"
            >
              Sources ({streamSources.length})
            </button>
          )}
        </div>
      </div>

      {showSourcesModal && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4 min-[360px]:p-5">
          <div className="w-full max-w-sm max-h-[85dvh] overflow-y-auto rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-5 space-y-3 text-left">
            <h3 className="text-base font-bold text-[#0A1222] dark:text-white">
              Supported Listen Sources
            </h3>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
              {hasPreview
                ? 'Stream the full song on a supported music platform:'
                : 'Direct playback is unavailable in preview. Choose a supported streaming source below to listen:'}
            </p>
            <div className="space-y-2">
              {streamSources.map((src) => (
                <button
                  key={src.provider}
                  type="button"
                  onClick={() => onOpenExternal(src.provider, src.url)}
                  className="w-full min-h-[44px] px-4 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white flex items-center justify-between hover:border-[#258BFF] transition-colors cursor-pointer"
                >
                  <span>Listen on {src.provider}</span>
                  <ExternalLink className="w-3.5 h-3.5 text-[#258BFF] dark:text-[#40D9FF]" />
                </button>
              ))}
            </div>
            <button
              type="button"
              onClick={() => setShowSourcesModal(false)}
              className="w-full min-h-[44px] rounded-xl bg-[#258BFF] text-white text-xs font-semibold cursor-pointer"
            >
              Close
            </button>
          </div>
        </div>
      )}
    </>
  );
}

export function MovieWatchCard({
  movie,
  isOnline,
  onWatchTrailer,
  onOpenWatchUrl,
}: {
  movie: MovieMedia;
  isOnline: boolean;
  onWatchTrailer: (title: string, url: string) => void;
  onOpenWatchUrl: (label: string, url: string) => void;
}) {
  const [checking, setChecking] = useState(true);
  const [discovery, setDiscovery] = useState<MovieContentDiscovery | null>(null);
  const [showWatchModal, setShowWatchModal] = useState(false);

  useEffect(() => {
    setChecking(true);
    const timer = window.setTimeout(() => {
      setDiscovery(discoverMovieContent(movie, isOnline));
      setChecking(false);
    }, 220);
    return () => window.clearTimeout(timer);
  }, [movie, isOnline]);

  const providers = discovery?.providers ?? [];
  const hasWatchSources =
    providers.length > 0 || Boolean(discovery?.watchPageUrl) || Boolean(discovery?.trailerUrl);

  return (
    <>
      <div className="w-full rounded-2xl bg-white dark:bg-[#101829] border border-[#258BFF]/35 p-4 text-left space-y-3">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Tv className="w-4 h-4 text-[#258BFF] dark:text-[#40D9FF]" />
            <h3 className="text-sm font-bold text-[#0A1222] dark:text-white">Watch</h3>
          </div>
          {checking && (
            <span className="w-4 h-4 rounded-full border-2 border-[#258BFF]/30 border-t-[#258BFF] animate-spin" />
          )}
        </div>

        <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
          {checking
            ? 'Checking verified streaming & watch sources…'
            : discovery?.availabilityNote}
        </p>

        {!checking && providers.length > 0 && (
          <p className="text-xs font-semibold text-[#2ED573]">
            Available on: {providers.map((p) => p.providerName).join(' · ')}
          </p>
        )}

        <div className="flex flex-wrap min-[340px]:flex-nowrap gap-2">
          <button
            type="button"
            disabled={checking || !hasWatchSources}
            onClick={() => setShowWatchModal(true)}
            className={`flex-1 min-h-[46px] px-3 rounded-xl text-xs font-semibold text-white inline-flex items-center justify-center gap-2 transition-colors ${
              checking || !hasWatchSources
                ? 'bg-slate-400 dark:bg-[#1E2A42] text-slate-200 cursor-not-allowed'
                : 'bg-[#258BFF] hover:bg-[#1761CC] cursor-pointer'
            }`}
          >
            <Play className="w-4 h-4" />
            <span>{hasWatchSources || checking ? 'Watch' : 'Unavailable'}</span>
          </button>

          {!checking && discovery?.trailerUrl && (
            <button
              type="button"
              onClick={() => onWatchTrailer(movie.title, discovery.trailerUrl!)}
              className="min-h-[46px] px-3.5 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white hover:border-[#258BFF] transition-colors cursor-pointer"
            >
              Trailer
            </button>
          )}
        </div>
      </div>

      {showWatchModal && discovery && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4 min-[360px]:p-5">
          <div className="w-full max-w-sm max-h-[85dvh] overflow-y-auto rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-5 space-y-3 text-left">
            <h3 className="text-base font-bold text-[#0A1222] dark:text-white">
              Where to Watch · {movie.title}
            </h3>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
              {discovery.availabilityNote}
            </p>

            {discovery.providers.length > 0 ? (
              <div className="space-y-2">
                {discovery.providers.map((p) => (
                  <div
                    key={`${p.accessType}-${p.providerId}`}
                    className="flex items-center justify-between rounded-xl border border-[#CFDBEE] dark:border-[#23324F] px-3.5 py-2.5"
                  >
                    <span className="text-xs font-semibold text-[#0A1222] dark:text-white">
                      {p.providerName}
                    </span>
                    <span
                      className={`text-[11px] font-semibold px-2 py-0.5 rounded-md ${
                        p.accessType === 'STREAM' || p.accessType === 'FREE'
                          ? 'bg-[#2ED573]/15 text-[#2ED573]'
                          : 'bg-[#258BFF]/15 text-[#258BFF] dark:text-[#40D9FF]'
                      }`}
                    >
                      {p.accessType}
                    </span>
                  </div>
                ))}
              </div>
            ) : (
              <div className="rounded-xl bg-[#FFB020]/12 border border-[#FFB020]/30 p-3 flex items-center gap-2">
                <Info className="w-4 h-4 text-[#FFB020] shrink-0" />
                <p className="text-xs text-[#FFB020]">
                  No streaming providers listed for this region.
                </p>
              </div>
            )}

            {discovery.watchPageUrl && (
              <button
                type="button"
                onClick={() => onOpenWatchUrl('TMDB Watch Options', discovery.watchPageUrl!)}
                className="w-full min-h-[44px] px-4 rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-xs font-semibold inline-flex items-center justify-center gap-2 cursor-pointer"
              >
                <span>Open Watch Options</span>
                <ExternalLink className="w-3.5 h-3.5" />
              </button>
            )}

            {discovery.trailerUrl && (
              <button
                type="button"
                onClick={() => onWatchTrailer(movie.title, discovery.trailerUrl!)}
                className="w-full min-h-[44px] px-4 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-2 cursor-pointer"
              >
                <Play className="w-3.5 h-3.5" />
                <span>Watch Official Trailer</span>
              </button>
            )}

            <p className="text-[11px] text-slate-500 dark:text-[#9AA8C7]">{discovery.attribution}</p>

            <button
              type="button"
              onClick={() => setShowWatchModal(false)}
              className="w-full min-h-[44px] rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white cursor-pointer"
            >
              Close
            </button>
          </div>
        </div>
      )}
    </>
  );
}
