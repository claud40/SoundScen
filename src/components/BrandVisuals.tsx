import React, { useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  CloudOff,
  Disc3,
  Film,
  Heart,
  Lock,
  Music,
  RefreshCw,
  Tv,
} from 'lucide-react';
import { MediaCategory, RecognitionConfidence } from '../types/soundscene';

export function SoundSceneLogo({ size = 36 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 48 48"
      fill="none"
      aria-label="SoundScene logo"
      className="shrink-0"
    >
      <defs>
        <linearGradient id="ssRingGrad" x1="6" y1="6" x2="42" y2="42" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#258BFF" />
          <stop offset="100%" stopColor="#40D9FF" />
        </linearGradient>
      </defs>
      <circle cx="24" cy="24" r="21" fill="#101B30" />
      <circle cx="24" cy="24" r="20" stroke="url(#ssRingGrad)" strokeWidth="3.2" />
      <path
        d="M11.5 34.5C7.2 29.2 7.2 18.8 11.5 13.5"
        stroke="#40D9FF"
        strokeWidth="2.4"
        strokeLinecap="round"
      />
      <path
        d="M36.5 13.5C40.8 18.8 40.8 29.2 36.5 34.5"
        stroke="#258BFF"
        strokeWidth="2.4"
        strokeLinecap="round"
      />
      <rect x="15" y="19" width="2.8" height="10" rx="1.4" fill="#40D9FF" />
      <path d="M21 16.5L32.5 24L21 31.5V16.5Z" fill="#FFFFFF" />
    </svg>
  );
}

interface MediaArtworkProps {
  imageUrl?: string;
  paletteSeed: [string, string];
  category: MediaCategory;
  title: string;
  className?: string;
}

export function MediaArtwork({
  imageUrl,
  paletteSeed,
  category,
  title,
  className = 'w-16 h-16 rounded-xl',
}: MediaArtworkProps) {
  const [imgFailed, setImgFailed] = useState(false);

  if (imageUrl && !imgFailed) {
    return (
      <div
        className={`relative overflow-hidden bg-[#101829] border border-[#23324F]/60 shrink-0 ${className}`}
      >
        <img
          src={imageUrl}
          alt={title}
          referrerPolicy="no-referrer"
          onError={() => setImgFailed(true)}
          className="w-full h-full object-cover"
        />
      </div>
    );
  }

  const FallbackIcon = category === 'MUSIC' ? Music : category === 'TV' ? Tv : Film;

  return (
    <div
      className={`relative overflow-hidden border border-white/10 shrink-0 flex flex-col items-center justify-center p-2 text-center ${className}`}
      style={{
        background: `linear-gradient(145deg, ${paletteSeed[0]} 0%, ${paletteSeed[1]} 100%)`,
      }}
    >
      <div className="absolute inset-0 opacity-20 bg-[radial-gradient(circle_at_top_right,#40D9FF,transparent_60%)]" />
      <FallbackIcon className="w-6 h-6 text-white/90 relative z-10 mb-1" />
      <span className="relative z-10 text-[10px] font-semibold leading-tight text-white/85 line-clamp-2">
        {title}
      </span>
    </div>
  );
}

export function confidenceMeta(confidence: RecognitionConfidence) {
  switch (confidence) {
    case 'CONFIRMED':
      return {
        label: 'Confirmed Match',
        textClass: 'text-[#2ED573]',
        Icon: CheckCircle2,
      };
    case 'PROBABLE':
      return {
        label: 'Probable Match',
        textClass: 'text-[#40D9FF]',
        Icon: CheckCircle2,
      };
    case 'AI_ASSISTED_POSSIBLE':
      return {
        label: 'AI-Assisted Possible Match',
        textClass: 'text-[#258BFF]',
        Icon: AlertTriangle,
      };
    case 'INCONCLUSIVE':
      return {
        label: 'Inconclusive',
        textClass: 'text-[#FFB020]',
        Icon: AlertTriangle,
      };
  }
}

export function ConfidenceLine({
  confidence,
  isSampleData = true,
}: {
  confidence: RecognitionConfidence;
  isSampleData?: boolean;
}) {
  const meta = confidenceMeta(confidence);
  const Icon = meta.Icon;
  return (
    <div className="flex flex-wrap items-center gap-x-2 gap-y-1 text-xs font-medium">
      <span className={`inline-flex items-center gap-1.5 font-semibold ${meta.textClass}`}>
        <Icon className="w-3.5 h-3.5 shrink-0" />
        <span>{meta.label}</span>
      </span>
      {isSampleData && (
        <>
          <span className="text-slate-500 dark:text-[#6B7B9C]" aria-hidden="true">
            ·
          </span>
          <span className="text-slate-600 dark:text-[#9AA8C7]">Sample Preview Result</span>
        </>
      )}
    </div>
  );
}

export function WaveformVisualizer({
  isListening,
  bars = 24,
}: {
  isListening: boolean;
  bars?: number;
}) {
  return (
    <div
      className="flex items-center justify-center gap-1 h-14 max-w-full overflow-hidden px-2"
      aria-label={isListening ? 'Audio waveform active' : 'Audio waveform idle'}
    >
      {Array.from({ length: bars }).map((_, idx) => {
        const center = (bars - 1) / 2;
        const dist = 1 - (Math.abs(idx - center) / (center + 1)) * 0.45;
        const baseHeight = isListening ? Math.round(44 * dist) : Math.round(14 * dist);
        const delay = `${(idx % 7) * 90}ms`;
        return (
          <span
            key={idx}
            style={{
              height: `${Math.max(8, baseHeight)}px`,
              animationDelay: delay,
            }}
            className={`w-1 rounded-full transition-opacity duration-200 ${
              idx % 3 === 0
                ? 'bg-gradient-to-b from-[#40D9FF] to-[#258BFF]'
                : 'bg-gradient-to-b from-[#258BFF] to-[#1761CC]'
            } ${isListening ? 'animate-wave-bar opacity-100' : 'opacity-50'}`}
          />
        );
      })}
    </div>
  );
}

export function RecognitionOrbButton({
  icon,
  label,
  isActive,
  onClick,
  sizeClass = 'w-32 h-32',
}: {
  icon: React.ReactNode;
  label: string;
  isActive: boolean;
  onClick: () => void;
  sizeClass?: string;
}) {
  return (
    <div className="relative flex items-center justify-center p-4 min-[380px]:p-6">
      <div
        className={`absolute inset-2 rounded-full border ${
          isActive
            ? 'border-[#40D9FF]/50 animate-orb-listen'
            : 'border-[#40D9FF]/25 animate-orb-breathe'
        }`}
      />
      <div
        className={`absolute inset-4 rounded-full bg-[radial-gradient(circle,rgba(37,139,255,0.34)_0%,rgba(64,217,255,0.08)_55%,transparent_75%)] ${
          isActive ? 'animate-orb-listen' : 'animate-orb-breathe'
        }`}
      />
      <button
        type="button"
        onClick={onClick}
        aria-label={label}
        className={`relative z-10 ${sizeClass} rounded-full bg-gradient-to-br from-[#258BFF] to-[#1761CC] text-white shadow-[0_12px_36px_rgba(37,139,255,0.45)] border border-[#40D9FF]/40 flex items-center justify-center transition-transform duration-150 active:scale-95 hover:brightness-110 focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-[#40D9FF] cursor-pointer`}
      >
        <div className="absolute inset-0 rounded-full bg-[radial-gradient(circle_at_30%_25%,rgba(64,217,255,0.32),transparent_60%)]" />
        <span className="relative z-10">{icon}</span>
      </button>
    </div>
  );
}

export function OfflineBanner() {
  return (
    <div className="w-full px-4 py-2.5 bg-[#FFB020]/15 border-b border-[#FFB020]/30 flex items-center gap-2.5 text-xs text-[#0A1222] dark:text-white">
      <CloudOff className="w-4 h-4 text-[#FFB020] shrink-0" />
      <span className="leading-snug">
        Offline mode — Saved discoveries and favourites remain available.
      </span>
    </div>
  );
}

export function LoadingStateView({ message }: { message: string }) {
  return (
    <div className="flex flex-col items-center justify-center py-10 px-6 text-center">
      <div className="w-10 h-10 rounded-full border-3 border-[#258BFF]/25 border-t-[#258BFF] animate-spin mb-4" />
      <p className="text-sm text-slate-600 dark:text-[#9AA8C7] max-w-xs">{message}</p>
    </div>
  );
}

export function EmptyStateView({
  icon,
  title,
  subtitle,
  actionLabel,
  onAction,
}: {
  icon: React.ReactNode;
  title: string;
  subtitle: string;
  actionLabel?: string;
  onAction?: () => void;
}) {
  return (
    <div className="flex flex-col items-center justify-center py-10 px-6 text-center">
      <div className="w-14 h-14 rounded-2xl bg-[#258BFF]/12 border border-[#258BFF]/25 flex items-center justify-center text-[#40D9FF] mb-4">
        {icon}
      </div>
      <h3 className="text-lg font-bold text-[#0A1222] dark:text-white mb-1.5">{title}</h3>
      <p className="text-sm text-slate-600 dark:text-[#9AA8C7] max-w-xs leading-relaxed mb-5">
        {subtitle}
      </p>
      {actionLabel && onAction && (
        <button
          type="button"
          onClick={onAction}
          className="min-h-[44px] px-5 py-2.5 rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-sm font-semibold transition-colors cursor-pointer whitespace-nowrap"
        >
          {actionLabel}
        </button>
      )}
    </div>
  );
}

export function ErrorStateView({
  message,
  onRetry,
}: {
  message: string;
  onRetry: () => void;
}) {
  return (
    <div className="rounded-2xl bg-[#FF5A67]/10 border border-[#FF5A67]/35 p-5 text-center flex flex-col items-center">
      <AlertTriangle className="w-8 h-8 text-[#FF5A67] mb-2.5" />
      <p className="text-sm text-[#0A1222] dark:text-white mb-4 leading-relaxed">{message}</p>
      <button
        type="button"
        onClick={onRetry}
        className="min-h-[44px] px-5 py-2.5 rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-sm font-semibold inline-flex items-center gap-2 transition-colors cursor-pointer"
      >
        <RefreshCw className="w-4 h-4" />
        <span>Retry</span>
      </button>
    </div>
  );
}

export function PermissionRationaleCard({
  title,
  explanation,
  onGrant,
}: {
  title: string;
  explanation: string;
  onGrant: () => void;
}) {
  return (
    <div className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-5 text-center flex flex-col items-center">
      <div className="w-12 h-12 rounded-xl bg-[#258BFF]/15 flex items-center justify-center text-[#258BFF] mb-3.5">
        <Lock className="w-6 h-6" />
      </div>
      <h3 className="text-base font-bold text-[#0A1222] dark:text-white mb-1.5">{title}</h3>
      <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed mb-4">
        {explanation}
      </p>
      <button
        type="button"
        onClick={onGrant}
        className="min-h-[44px] w-full rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-sm font-semibold transition-colors cursor-pointer"
      >
        Grant Permission
      </button>
    </div>
  );
}

export function MediaRowCard({
  title,
  subtitle,
  metaLine,
  artworkUrl,
  paletteSeed,
  category,
  isFavourite,
  onToggleFavourite,
  onClick,
}: {
  title: string;
  subtitle: string;
  metaLine?: string;
  artworkUrl?: string;
  paletteSeed: [string, string];
  category: MediaCategory;
  isFavourite?: boolean;
  onToggleFavourite?: () => void;
  onClick: () => void;
}) {
  return (
    <div className="flex items-center gap-3 p-3 rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F]/80 hover:border-[#258BFF]/50 transition-colors">
      <button
        type="button"
        onClick={onClick}
        className="flex items-center gap-3 flex-1 min-w-0 text-left cursor-pointer"
      >
        <MediaArtwork
          imageUrl={artworkUrl}
          paletteSeed={paletteSeed}
          category={category}
          title={title}
          className="w-16 h-16 rounded-xl"
        />
        <div className="min-w-0 flex-1">
          <p className="text-sm font-semibold text-[#0A1222] dark:text-white truncate">{title}</p>
          <p className="text-xs text-slate-600 dark:text-[#9AA8C7] truncate mt-0.5">{subtitle}</p>
          {metaLine && (
            <p className="text-[11px] font-medium text-[#258BFF] dark:text-[#40D9FF] truncate mt-1">
              {metaLine}
            </p>
          )}
        </div>
      </button>
      {onToggleFavourite && (
        <button
          type="button"
          onClick={onToggleFavourite}
          aria-label={isFavourite ? 'Remove from favourites' : 'Add to favourites'}
          className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl hover:bg-slate-100 dark:hover:bg-[#162238] transition-colors cursor-pointer shrink-0"
        >
          <Heart
            className={`w-5 h-5 ${
              isFavourite
                ? 'fill-[#FF5A67] text-[#FF5A67]'
                : 'text-slate-400 dark:text-[#9AA8C7]'
            }`}
          />
        </button>
      )}
    </div>
  );
}

export function TmdbAttributionFooter() {
  return (
    <div className="rounded-xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F]/60 px-3.5 py-2.5 text-center text-[11px] text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
      Movie & TV metadata attribution: This product uses the TMDB API in production but is not
      endorsed or certified by TMDB.
    </div>
  );
}

export function SampleNoticeInline() {
  return (
    <div className="flex items-center gap-2 text-[11px] text-slate-600 dark:text-[#9AA8C7] py-1">
      <Disc3 className="w-3.5 h-3.5 text-[#40D9FF] shrink-0" />
      <span>Interactive preview uses sample catalog data until API keys are configured.</span>
    </div>
  );
}
