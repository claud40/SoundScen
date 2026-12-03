import React, { useState } from 'react';
import {
  ArrowRight,
  AudioLines,
  Camera,
  ChevronRight,
  Film,
  Heart,
  Music,
  Search,
  ShieldCheck,
  User,
} from 'lucide-react';
import { DiscoveryRecord, PreviewRoute, UserProfile } from '../../types/soundscene';
import {
  MediaArtwork,
  OfflineBanner,
  RecognitionOrbButton,
  SoundSceneLogo,
} from '../BrandVisuals';

interface OnboardingScreenProps {
  onFinish: () => void;
}

const ONBOARDING_PAGES = [
  {
    title: 'Discover Music Instantly',
    body: 'Tap the listening orb to capture nearby tracks and reveal album art, release details, and listening links in seconds.',
    accent: 'text-[#258BFF]',
    bg: 'bg-[#258BFF]/15 border-[#258BFF]/30',
    Icon: Music,
  },
  {
    title: 'Identify Movies by Sound or Scene',
    body: 'Listen to film dialogue or scan up to four camera frames of any scene on screen to see candidate matches and cast details.',
    accent: 'text-[#40D9FF]',
    bg: 'bg-[#40D9FF]/15 border-[#40D9FF]/30',
    Icon: Camera,
  },
  {
    title: 'Offline History & Guest Mode',
    body: 'Start immediately without an account. Your discoveries and favourites stay saved locally on device, with optional cloud sync.',
    accent: 'text-[#2ED573]',
    bg: 'bg-[#2ED573]/15 border-[#2ED573]/30',
    Icon: ShieldCheck,
  },
];

export function OnboardingScreen({ onFinish }: OnboardingScreenProps) {
  const [page, setPage] = useState(0);
  const current = ONBOARDING_PAGES[page];
  const Icon = current.Icon;

  return (
    <div className="flex flex-col min-h-full overflow-y-auto justify-between gap-6 p-4 min-[360px]:p-5 @md:p-8 bg-[#F3F6FB] dark:bg-[#080D18]">
      <div className="flex items-center justify-between shrink-0">
        <div className="flex items-center gap-2.5">
          <SoundSceneLogo size={32} />
          <span className="text-base font-bold text-[#0A1222] dark:text-white">SoundScene</span>
        </div>
        <button
          type="button"
          onClick={onFinish}
          className="min-h-[44px] px-3 text-sm font-semibold text-[#258BFF] hover:underline cursor-pointer"
        >
          Skip
        </button>
      </div>

      <div className="flex flex-col items-center text-center px-2 my-auto py-2">
        <div
          className={`w-24 h-24 min-[380px]:w-28 min-[380px]:h-28 rounded-3xl border flex items-center justify-center mb-5 min-[380px]:mb-6 ${current.bg}`}
        >
          <Icon className={`w-10 h-10 min-[380px]:w-12 min-[380px]:h-12 ${current.accent}`} />
        </div>
        <h2 className="text-xl min-[380px]:text-2xl font-bold text-[#0A1222] dark:text-white mb-3 text-balance">
          {current.title}
        </h2>
        <p className="text-sm text-slate-600 dark:text-[#9AA8C7] leading-relaxed max-w-xs @md:max-w-md">
          {current.body}
        </p>
      </div>

      <div className="space-y-4">
        <div className="flex items-center justify-center gap-2">
          {ONBOARDING_PAGES.map((_, idx) => (
            <button
              key={idx}
              type="button"
              aria-label={`Onboarding step ${idx + 1}`}
              onClick={() => setPage(idx)}
              className={`h-2 rounded-full transition-all cursor-pointer ${
                idx === page ? 'w-7 bg-[#258BFF]' : 'w-2 bg-[#CFDBEE] dark:bg-[#23324F]'
              }`}
            />
          ))}
        </div>

        <button
          type="button"
          onClick={() => {
            if (page < ONBOARDING_PAGES.length - 1) {
              setPage((p) => p + 1);
            } else {
              onFinish();
            }
          }}
          className="w-full min-h-[48px] rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white font-semibold text-sm transition-colors cursor-pointer"
        >
          {page < ONBOARDING_PAGES.length - 1 ? 'Continue' : 'Get Started in Guest Mode'}
        </button>
      </div>
    </div>
  );
}

interface HomeScreenProps {
  user: UserProfile;
  isOnline: boolean;
  favouritesCount: number;
  recentDiscoveries: DiscoveryRecord[];
  onNavigate: (route: PreviewRoute) => void;
  onOpenDiscovery: (record: DiscoveryRecord) => void;
}

export function HomeScreen({
  user,
  isOnline,
  favouritesCount,
  recentDiscoveries,
  onNavigate,
  onOpenDiscovery,
}: HomeScreenProps) {
  return (
    <div className="flex flex-col pb-6">
      {!isOnline && <OfflineBanner />}

      {/* App Top Bar */}
      <div className="flex items-center justify-between px-4 min-[360px]:px-5 @md:px-7 pt-4 pb-3">
        <div className="flex items-center gap-2.5 min-w-0">
          <SoundSceneLogo size={36} />
          <span className="text-lg font-bold tracking-tight text-[#0A1222] dark:text-white truncate">
            SoundScene
          </span>
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={() => onNavigate('search')}
            aria-label="Search Media"
            className="w-11 h-11 rounded-full bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] flex items-center justify-center text-[#0A1222] dark:text-white hover:border-[#258BFF] transition-colors cursor-pointer"
          >
            <Search className="w-5 h-5" />
          </button>

          <button
            type="button"
            onClick={() => onNavigate('profile')}
            aria-label="Open Profile"
            className="w-11 h-11 rounded-full bg-gradient-to-br from-[#258BFF]/25 to-[#40D9FF]/15 border border-[#258BFF]/60 flex items-center justify-center text-[#0A1222] dark:text-[#40D9FF] font-bold text-sm cursor-pointer"
          >
            {!user.isGuest && user.displayName ? (
              user.displayName.charAt(0).toUpperCase()
            ) : (
              <User className="w-5 h-5" />
            )}
          </button>
        </div>
      </div>

      {/* Welcome Heading */}
      <div className="px-4 min-[360px]:px-5 @md:px-7 pt-1 pb-4">
        <h1 className="text-xl min-[360px]:text-2xl font-bold tracking-tight text-[#0A1222] dark:text-white text-balance leading-tight">
          Discover Something New.
        </h1>
        <p className="text-sm text-slate-600 dark:text-[#9AA8C7] mt-1.5">
          Find the music you hear and the movies you watch.
        </p>
      </div>

      {/* Primary Hero Recognition Card */}
      <div className="px-4 min-[360px]:px-5 @md:px-7">
        <div className="rounded-3xl bg-white dark:bg-[#101829] border border-[#258BFF]/25 bg-[radial-gradient(circle_at_top,rgba(37,139,255,0.14),transparent_68%)] px-4 min-[360px]:px-5 py-5 flex flex-col items-center text-center shadow-sm">
          <h2 className="text-base font-semibold text-[#0A1222] dark:text-white">
            What are you discovering today?
          </h2>
          <RecognitionOrbButton
            icon={<AudioLines className="w-10 h-10 min-[380px]:w-12 min-[380px]:h-12" />}
            label="Tap to Identify Music"
            isActive={false}
            onClick={() => onNavigate('music')}
            sizeClass="w-28 h-28 min-[380px]:w-32 min-[380px]:h-32"
          />
          <p className="text-xs font-medium text-[#258BFF] dark:text-[#40D9FF]">
            Tap to listen for music playing nearby
          </p>
        </div>
      </div>

      {/* Two Large Recognition Cards */}
      <div className="px-4 min-[360px]:px-5 @md:px-7 mt-4 grid grid-cols-1 min-[340px]:grid-cols-2 gap-3">
        <button
          type="button"
          onClick={() => onNavigate('music')}
          className="text-left rounded-2xl bg-white dark:bg-[#101829] border border-[#258BFF]/30 p-4 hover:border-[#258BFF] transition-colors cursor-pointer flex flex-col justify-between min-h-[136px]"
        >
          <div className="flex items-center justify-between w-full">
            <div className="w-10 h-10 rounded-xl bg-[#258BFF]/15 text-[#258BFF] flex items-center justify-center">
              <Music className="w-5 h-5" />
            </div>
            <ArrowRight className="w-4 h-4 text-slate-400 dark:text-[#9AA8C7]" />
          </div>
          <div className="mt-4">
            <p className="text-sm font-bold text-[#0A1222] dark:text-white">Identify Music</p>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7] mt-0.5 leading-snug">
              Listen & match tracks around you
            </p>
          </div>
        </button>

        <button
          type="button"
          onClick={() => onNavigate('movies')}
          className="text-left rounded-2xl bg-white dark:bg-[#101829] border border-[#40D9FF]/30 p-4 hover:border-[#40D9FF] transition-colors cursor-pointer flex flex-col justify-between min-h-[136px]"
        >
          <div className="flex items-center justify-between w-full">
            <div className="w-10 h-10 rounded-xl bg-[#40D9FF]/15 text-[#258BFF] dark:text-[#40D9FF] flex items-center justify-center">
              <Film className="w-5 h-5" />
            </div>
            <ArrowRight className="w-4 h-4 text-slate-400 dark:text-[#9AA8C7]" />
          </div>
          <div className="mt-4">
            <p className="text-sm font-bold text-[#0A1222] dark:text-white">Identify Movie</p>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7] mt-0.5 leading-snug">
              Scan scenes or film dialogue
            </p>
          </div>
        </button>
      </div>

      {/* Quick Favourites Row */}
      <div className="px-4 min-[360px]:px-5 @md:px-7 mt-3.5">
        <button
          type="button"
          onClick={() => onNavigate('favourites')}
          className="w-full rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] px-4 py-3.5 flex items-center gap-3.5 hover:border-[#258BFF]/50 transition-colors cursor-pointer text-left"
        >
          <div className="w-10 h-10 rounded-xl bg-[#FF5A67]/15 text-[#FF5A67] flex items-center justify-center shrink-0">
            <Heart className="w-5 h-5 fill-[#FF5A67]" />
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-sm font-semibold text-[#0A1222] dark:text-white">Favourites</p>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7] tabular-nums">
              {favouritesCount === 0
                ? 'Your saved songs, movies & shows'
                : `${favouritesCount} saved item${favouritesCount === 1 ? '' : 's'}`}
            </p>
          </div>
          <ChevronRight className="w-4 h-4 text-slate-400 dark:text-[#9AA8C7]" />
        </button>
      </div>

      {/* Recent Discoveries Horizontal Carousel */}
      <div className="mt-5">
        <div className="flex items-center justify-between px-4 min-[360px]:px-5 @md:px-7 mb-2.5">
          <h3 className="text-base font-bold text-[#0A1222] dark:text-white">Recent Discoveries</h3>
          <button
            type="button"
            onClick={() => onNavigate('discoveries')}
            className="min-h-[40px] px-2 text-xs font-semibold text-[#258BFF] hover:underline cursor-pointer"
          >
            View all
          </button>
        </div>

        {recentDiscoveries.length === 0 ? (
          <div className="mx-4 min-[360px]:mx-5 @md:mx-7 rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-4 text-xs text-slate-600 dark:text-[#9AA8C7]">
            Your identified songs and movies appear here for quick offline access.
          </div>
        ) : (
          <div className="flex gap-3 overflow-x-auto px-4 min-[360px]:px-5 @md:px-7 pb-2 preview-scroll">
            {recentDiscoveries.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => onOpenDiscovery(item)}
                className="w-32 min-[360px]:w-36 @md:w-44 shrink-0 rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-2.5 text-left hover:border-[#258BFF] transition-colors cursor-pointer"
              >
                <MediaArtwork
                  imageUrl={item.artworkUrl}
                  paletteSeed={item.paletteSeed}
                  category={item.mediaCategory}
                  title={item.title}
                  className="w-full h-28 min-[360px]:h-32 @md:h-40 rounded-xl"
                />
                <p className="text-[11px] font-medium text-[#258BFF] dark:text-[#40D9FF] mt-2">
                  {item.mediaCategory === 'MUSIC' ? 'Music' : 'Movie'}
                </p>
                <p className="text-sm font-semibold text-[#0A1222] dark:text-white truncate mt-0.5">
                  {item.title}
                </p>
                <p className="text-xs text-slate-600 dark:text-[#9AA8C7] truncate">
                  {item.mediaCategory === 'MUSIC'
                    ? item.subtitle
                    : item.releaseYear || item.subtitle}
                </p>
              </button>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
