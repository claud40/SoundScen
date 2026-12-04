import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Compass,
  Film,
  History,
  Home,
  Moon,
  Music,
  RotateCcw,
  SlidersHorizontal,
  Sun,
  User,
  Wifi,
  WifiOff,
  X,
} from 'lucide-react';
import { SoundSceneLogo } from './components/BrandVisuals';
import { LaunchGlassAnimation } from './components/LaunchGlassAnimation';
import { HomeScreen, OnboardingScreen } from './components/screens/HomeAndOnboarding';
import {
  DiscoveriesScreen,
  FavouritesScreen,
  ProfileScreen,
  SearchExploreScreen,
  SettingsScreen,
} from './components/screens/LibraryAndAccountScreens';
import {
  MovieRecognitionScreen,
  MusicRecognitionScreen,
} from './components/screens/RecognitionScreens';
import {
  MovieDetailsScreen,
  MovieResultScreen,
  MusicResultScreen,
} from './components/screens/ResultScreens';
import {
  INITIAL_DISCOVERIES,
  INITIAL_FAVOURITES,
  INITIAL_RECENT_SEARCHES,
  SAMPLE_AUDIO_MOVIE_RESULT,
  SAMPLE_CAMERA_SCENE_URL,
  SAMPLE_MOVIES,
  SAMPLE_MUSIC_TRACKS,
  SAMPLE_VISUAL_MOVIE_RESULT,
  SCREEN_SOURCE_MAP,
} from './data/sampleCatalog';
import { DownloadMediaQuery, VidMatePreviewScenario } from './downloads/downloadIntegration';
import {
  DiscoveryRecord,
  FavouriteItem,
  MovieMedia,
  MovieRecognitionResult,
  MovieScanPhase,
  MusicScanPhase,
  MusicTrack,
  PreviewRoute,
  ThemeMode,
  UserProfile,
  UserSettings,
} from './types/soundscene';

const BOTTOM_TAB_ROUTES: Array<{
  route: PreviewRoute;
  label: string;
  Icon: React.ComponentType<{ className?: string }>;
}> = [
  { route: 'home', label: 'Home', Icon: Home },
  { route: 'music', label: 'Music', Icon: Music },
  { route: 'movies', label: 'Movies', Icon: Film },
  { route: 'discoveries', label: 'Discoveries', Icon: History },
  { route: 'profile', label: 'Profile', Icon: User },
];

const INSPECTOR_SCREENS: Array<{ route: PreviewRoute; label: string }> = [
  { route: 'home', label: 'Home' },
  { route: 'music', label: 'Music Scan' },
  { route: 'movies', label: 'Movie Scan' },
  { route: 'music-result', label: 'Music Result' },
  { route: 'movie-result', label: 'Movie Result' },
  { route: 'movie-details', label: 'Movie Details' },
  { route: 'discoveries', label: 'Discoveries' },
  { route: 'favourites', label: 'Favourites' },
  { route: 'search', label: 'Search' },
  { route: 'profile', label: 'Profile' },
  { route: 'settings', label: 'Settings' },
  { route: 'onboarding', label: 'Onboarding' },
];

export default function App() {
  const [routeStack, setRouteStack] = useState<PreviewRoute[]>(['home']);
  const currentRoute = routeStack[routeStack.length - 1];

  // App state matching ViewModels
  const [discoveries, setDiscoveries] = useState<DiscoveryRecord[]>(INITIAL_DISCOVERIES);
  const [favourites, setFavourites] = useState<FavouriteItem[]>(INITIAL_FAVOURITES);
  const [recentSearches, setRecentSearches] = useState<string[]>(INITIAL_RECENT_SEARCHES);
  const [isOnline, setIsOnline] = useState(true);

  const [settings, setSettings] = useState<UserSettings>({
    themeMode: 'DARK',
    notificationsEnabled: true,
    micGranted: true,
    cameraGranted: true,
  });

  const [user, setUser] = useState<UserProfile>({
    displayName: 'Guest Explorer',
    email: null,
    isGuest: true,
    isEmailVerified: false,
    cloudSyncEnabled: false,
  });

  // Active recognition & selection states
  const [selectedTrack, setSelectedTrack] = useState<MusicTrack>(SAMPLE_MUSIC_TRACKS[0]);
  const [movieResult, setMovieResult] = useState<MovieRecognitionResult>(
    SAMPLE_VISUAL_MOVIE_RESULT
  );
  const [selectedMovie, setSelectedMovie] = useState<MovieMedia>(SAMPLE_MOVIES[0]);

  const [musicPhase, setMusicPhase] = useState<MusicScanPhase>('idle');
  const [musicElapsed, setMusicElapsed] = useState(0);

  const [moviePhase, setMoviePhase] = useState<MovieScanPhase>('hub');
  const [movieElapsed, setMovieElapsed] = useState(0);
  const [capturedFrames, setCapturedFrames] = useState<string[]>([SAMPLE_CAMERA_SCENE_URL]);
  const [searchSeed, setSearchSeed] = useState<{
    query: string;
    tab: 'MOVIES' | 'TV' | 'MUSIC';
  }>({ query: '', tab: 'MOVIES' });
  const [vidMateScenario, setVidMateScenario] =
    useState<VidMatePreviewScenario>('unsupported-api');

  // Launch broken-glass intro & toast / mobile inspector drawer
  const [showLaunchIntro, setShowLaunchIntro] = useState(true);
  const [introRunKey, setIntroRunKey] = useState(0);
  const [toast, setToast] = useState<string | null>(null);
  const [mobileControlsOpen, setMobileControlsOpen] = useState(false);

  const timerRef = useRef<number | null>(null);

  const resolvedDark = useMemo(() => {
    if (settings.themeMode === 'DARK') return true;
    if (settings.themeMode === 'LIGHT') return false;
    return window.matchMedia?.('(prefers-color-scheme: dark)').matches ?? true;
  }, [settings.themeMode]);

  useEffect(() => {
    const root = document.documentElement;
    if (resolvedDark) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
  }, [resolvedDark]);

  useEffect(() => {
    if (!toast) return;
    const id = window.setTimeout(() => setToast(null), 3200);
    return () => window.clearTimeout(id);
  }, [toast]);

  const clearTimer = () => {
    if (timerRef.current !== null) {
      window.clearInterval(timerRef.current);
      timerRef.current = null;
    }
  };

  useEffect(() => clearTimer, []);

  const favouriteKeys = useMemo(
    () => new Set(favourites.map((f) => `${f.mediaCategory}:${f.externalId}`)),
    [favourites]
  );

  const navigateTo = (route: PreviewRoute) => {
    if (route === 'search') {
      setSearchSeed({ query: '', tab: 'MOVIES' });
    }
    setRouteStack((prev) => {
      if (BOTTOM_TAB_ROUTES.some((b) => b.route === route)) {
        return [route];
      }
      if (prev[prev.length - 1] === route) return prev;
      return [...prev, route];
    });
  };

  const openSearch = (query = '', tab: 'MOVIES' | 'TV' | 'MUSIC' = 'MOVIES') => {
    setSearchSeed({ query, tab });
    setRouteStack((prev) => (prev[prev.length - 1] === 'search' ? prev : [...prev, 'search']));
  };

  const navigateBack = () => {
    setRouteStack((prev) => (prev.length > 1 ? prev.slice(0, -1) : ['home']));
  };

  const showToast = (msg: string) => setToast(msg);

  const addDiscovery = (record: DiscoveryRecord) => {
    setDiscoveries((prev) => [record, ...prev.filter((r) => r.externalId !== record.externalId)]);
  };

  const toggleFavouriteTrack = (track: MusicTrack) => {
    const key = `MUSIC:${track.id}`;
    setFavourites((prev) => {
      if (prev.some((f) => `${f.mediaCategory}:${f.externalId}` === key)) {
        showToast(`Removed "${track.title}" from Favourites`);
        return prev.filter((f) => `${f.mediaCategory}:${f.externalId}` !== key);
      }
      showToast(`Saved "${track.title}" to Favourites`);
      return [
        {
          id: `fav_${Date.now()}`,
          mediaCategory: 'MUSIC',
          title: track.title,
          subtitle: track.artist,
          artworkUrl: track.artworkUrl,
          paletteSeed: track.paletteSeed,
          externalId: track.id,
          releaseYear: track.releaseDate?.slice(0, 4),
          addedAtMillis: Date.now(),
        },
        ...prev,
      ];
    });
  };

  const toggleFavouriteMovie = (movie: MovieMedia) => {
    const key = `${movie.mediaCategory}:${movie.tmdbId}`;
    setFavourites((prev) => {
      if (prev.some((f) => `${f.mediaCategory}:${f.externalId}` === key)) {
        showToast(`Removed "${movie.title}" from Favourites`);
        return prev.filter((f) => `${f.mediaCategory}:${f.externalId}` !== key);
      }
      showToast(`Saved "${movie.title}" to Favourites`);
      return [
        {
          id: `fav_${Date.now()}`,
          mediaCategory: movie.mediaCategory,
          title: movie.title,
          subtitle: movie.genres.join(' · '),
          artworkUrl: movie.posterUrl,
          paletteSeed: movie.paletteSeed,
          externalId: String(movie.tmdbId),
          releaseYear: movie.releaseYear,
          addedAtMillis: Date.now(),
        },
        ...prev,
      ];
    });
  };

  const toggleFavouriteDiscovery = (record: DiscoveryRecord) => {
    const key = `${record.mediaCategory}:${record.externalId}`;
    setFavourites((prev) => {
      if (prev.some((f) => `${f.mediaCategory}:${f.externalId}` === key)) {
        return prev.filter((f) => `${f.mediaCategory}:${f.externalId}` !== key);
      }
      return [
        {
          id: `fav_${Date.now()}`,
          mediaCategory: record.mediaCategory,
          title: record.title,
          subtitle: record.subtitle,
          artworkUrl: record.artworkUrl,
          paletteSeed: record.paletteSeed,
          externalId: record.externalId,
          releaseYear: record.releaseYear,
          addedAtMillis: Date.now(),
        },
        ...prev,
      ];
    });
  };

  const startMusicRecognitionDemo = () => {
    clearTimer();
    if (!settings.micGranted) {
      setMusicPhase('permission-denied');
      return;
    }
    setMusicPhase('listening');
    setMusicElapsed(1);
    let sec = 1;
    timerRef.current = window.setInterval(() => {
      sec += 1;
      if (sec <= 3) {
        setMusicElapsed(sec);
      } else if (sec === 4) {
        setMusicPhase('matching');
      } else {
        clearTimer();
        const nextTrack =
          SAMPLE_MUSIC_TRACKS[
            (SAMPLE_MUSIC_TRACKS.findIndex((t) => t.id === selectedTrack.id) + 1) %
              SAMPLE_MUSIC_TRACKS.length
          ];
        setSelectedTrack(nextTrack);
        addDiscovery({
          id: `disc_${Date.now()}`,
          mediaCategory: 'MUSIC',
          recognitionMethod: 'AUDIO_FINGERPRINT',
          confidence: nextTrack.confidence,
          title: nextTrack.title,
          subtitle: nextTrack.artist,
          artworkUrl: nextTrack.artworkUrl,
          paletteSeed: nextTrack.paletteSeed,
          externalId: nextTrack.id,
          releaseYear: nextTrack.releaseDate?.slice(0, 4),
          recognisedAtMillis: Date.now(),
          isSampleData: true,
        });
        setMusicPhase('idle');
        navigateTo('music-result');
      }
    }, 650);
  };

  const startMovieAudioDemo = () => {
    clearTimer();
    if (!settings.micGranted) {
      showToast('Grant microphone permission first to test audio scan.');
      return;
    }
    setMoviePhase('recording-audio');
    setMovieElapsed(1);
    let sec = 1;
    timerRef.current = window.setInterval(() => {
      sec += 1;
      if (sec <= 3) {
        setMovieElapsed(sec);
      } else if (sec === 4) {
        setMoviePhase('analyzing');
      } else {
        clearTimer();
        setMovieResult({ ...SAMPLE_AUDIO_MOVIE_RESULT, recognisedAtMillis: Date.now() });
        const top = SAMPLE_AUDIO_MOVIE_RESULT.candidates[0].media;
        addDiscovery({
          id: `disc_${Date.now()}`,
          mediaCategory: top.mediaCategory,
          recognitionMethod: 'MOVIE_AUDIO',
          confidence: 'PROBABLE',
          title: top.title,
          subtitle: top.genres.join(' · '),
          artworkUrl: top.posterUrl,
          paletteSeed: top.paletteSeed,
          externalId: String(top.tmdbId),
          releaseYear: top.releaseYear,
          recognisedAtMillis: Date.now(),
          isSampleData: true,
        });
        setMoviePhase('hub');
        navigateTo('movie-result');
      }
    }, 650);
  };

  const analyzeVisualFramesDemo = () => {
    clearTimer();
    setMoviePhase('analyzing');
    timerRef.current = window.setTimeout(() => {
      setMovieResult({ ...SAMPLE_VISUAL_MOVIE_RESULT, recognisedAtMillis: Date.now() });
      const top = SAMPLE_VISUAL_MOVIE_RESULT.candidates[0].media;
      addDiscovery({
        id: `disc_${Date.now()}`,
        mediaCategory: top.mediaCategory,
        recognitionMethod: 'MOVIE_VISUAL',
        confidence: 'AI_ASSISTED_POSSIBLE',
        title: top.title,
        subtitle: top.genres.join(' · '),
        artworkUrl: top.posterUrl,
        paletteSeed: top.paletteSeed,
        externalId: String(top.tmdbId),
        releaseYear: top.releaseYear,
        recognisedAtMillis: Date.now(),
        isSampleData: true,
      });
      setMoviePhase('hub');
      navigateTo('movie-result');
    }, 1100);
  };

  const handleOpenDiscovery = (record: DiscoveryRecord) => {
    if (record.mediaCategory === 'MUSIC') {
      const found =
        SAMPLE_MUSIC_TRACKS.find((t) => t.id === record.externalId) || SAMPLE_MUSIC_TRACKS[0];
      setSelectedTrack(found);
      navigateTo('music-result');
    } else {
      const found =
        SAMPLE_MOVIES.find((m) => String(m.tmdbId) === record.externalId) || SAMPLE_MOVIES[0];
      setSelectedMovie(found);
      navigateTo('movie-details');
    }
  };

  const handleOpenFavourite = (item: FavouriteItem) => {
    if (item.mediaCategory === 'MUSIC') {
      const found =
        SAMPLE_MUSIC_TRACKS.find((t) => t.id === item.externalId) || SAMPLE_MUSIC_TRACKS[0];
      setSelectedTrack(found);
      navigateTo('music-result');
    } else {
      const found =
        SAMPLE_MOVIES.find((m) => String(m.tmdbId) === item.externalId) || SAMPLE_MOVIES[0];
      setSelectedMovie(found);
      navigateTo('movie-details');
    }
  };

  const resetPreviewData = () => {
    clearTimer();
    setDiscoveries(INITIAL_DISCOVERIES);
    setFavourites(INITIAL_FAVOURITES);
    setRecentSearches(INITIAL_RECENT_SEARCHES);
    setMusicPhase('idle');
    setMoviePhase('hub');
    setVidMateScenario('unsupported-api');
    setIsOnline(true);
    setSettings({
      themeMode: 'DARK',
      notificationsEnabled: true,
      micGranted: true,
      cameraGranted: true,
    });
    setUser({
      displayName: 'Guest Explorer',
      email: null,
      isGuest: true,
      isEmailVerified: false,
      cloudSyncEnabled: false,
    });
    setRouteStack(['home']);
    showToast('Reset preview to initial sample data.');
  };

  const showBottomBar = BOTTOM_TAB_ROUTES.some((b) => b.route === currentRoute);
  const sourceMeta = SCREEN_SOURCE_MAP[currentRoute] || SCREEN_SOURCE_MAP.home;

  const renderActiveScreen = () => {
    switch (currentRoute) {
      case 'onboarding':
        return <OnboardingScreen onFinish={() => navigateTo('home')} />;
      case 'home':
        return (
          <HomeScreen
            user={user}
            isOnline={isOnline}
            favouritesCount={favourites.length}
            recentDiscoveries={discoveries}
            onNavigate={navigateTo}
            onOpenDiscovery={handleOpenDiscovery}
          />
        );
      case 'music':
        return (
          <MusicRecognitionScreen
            phase={musicPhase}
            elapsedSeconds={musicElapsed}
            micGranted={settings.micGranted}
            isOnline={isOnline}
            onStartListening={startMusicRecognitionDemo}
            onCancelListening={() => {
              clearTimer();
              setMusicPhase('idle');
            }}
            onGrantMic={() => {
              setSettings((s) => ({ ...s, micGranted: true }));
              setMusicPhase('idle');
            }}
            onOpenSearch={() => openSearch('', 'MUSIC')}
            onPhaseChange={setMusicPhase}
          />
        );
      case 'movies':
        return (
          <MovieRecognitionScreen
            phase={moviePhase}
            elapsedSeconds={movieElapsed}
            capturedFrames={capturedFrames}
            cameraGranted={settings.cameraGranted}
            micGranted={settings.micGranted}
            isOnline={isOnline}
            onStartAudioRecognition={startMovieAudioDemo}
            onOpenCamera={() => setMoviePhase('camera')}
            onCloseCamera={() => setMoviePhase('hub')}
            onCaptureSampleFrame={() =>
              setCapturedFrames((prev) =>
                prev.length < 4 ? [...prev, SAMPLE_CAMERA_SCENE_URL] : prev
              )
            }
            onRemoveFrame={(idx) =>
              setCapturedFrames((prev) => prev.filter((_, i) => i !== idx))
            }
            onClearFrames={() => setCapturedFrames([])}
            onAnalyzeFrames={analyzeVisualFramesDemo}
            onCancel={() => {
              clearTimer();
              setMoviePhase('hub');
            }}
            onGrantCamera={() => setSettings((s) => ({ ...s, cameraGranted: true }))}
            onGrantMic={() => setSettings((s) => ({ ...s, micGranted: true }))}
          />
        );
      case 'music-result':
        return (
          <MusicResultScreen
            track={selectedTrack}
            isFavourite={favouriteKeys.has(`MUSIC:${selectedTrack.id}`)}
            isOnline={isOnline}
            vidMateScenario={vidMateScenario}
            onVidMateScenarioChange={setVidMateScenario}
            onLaunchVidMate={(q: DownloadMediaQuery) =>
              showToast(`Opened VidMate & copied "${q.title}" for authorized download lookup.`)
            }
            onInstallVidMate={(url: string) =>
              showToast(`Opens official install page (${url}) in Android browser.`)
            }
            onBack={navigateBack}
            onRetry={() => {
              navigateTo('music');
              setMusicPhase('idle');
            }}
            onSearchTrack={(trackQuery) => openSearch(trackQuery, 'MUSIC')}
            onToggleFavourite={() => toggleFavouriteTrack(selectedTrack)}
            onShare={(msg) => showToast(`Share sheet: "${msg}"`)}
            onOpenExternal={(provider) =>
              showToast(`Preview action: Opens ${selectedTrack.title} in ${provider} on Android.`)
            }
          />
        );
      case 'movie-result':
        return (
          <MovieResultScreen
            result={movieResult}
            favouriteKeys={favouriteKeys}
            isOnline={isOnline}
            vidMateScenario={vidMateScenario}
            onVidMateScenarioChange={setVidMateScenario}
            onLaunchVidMate={(q: DownloadMediaQuery) =>
              showToast(`Opened VidMate & copied "${q.title}" for authorized download lookup.`)
            }
            onInstallVidMate={(url: string) =>
              showToast(`Opens official install page (${url}) in Android browser.`)
            }
            onBack={navigateBack}
            onRetry={() => {
              navigateTo('movies');
              setMoviePhase('hub');
            }}
            onOpenMovieDetails={(movie) => {
              setSelectedMovie(movie);
              navigateTo('movie-details');
            }}
            onToggleFavouriteMovie={toggleFavouriteMovie}
            onShare={(msg) => showToast(`Share sheet: "${msg}"`)}
            onWatchTrailer={(title) =>
              showToast(`Trailer action: Launches trailer for "${title}" on device.`)
            }
            onOpenWatchUrl={(label) =>
              showToast(`Preview action: Opens ${label} in Android browser.`)
            }
          />
        );
      case 'movie-details':
        return (
          <MovieDetailsScreen
            movie={selectedMovie}
            isFavourite={favouriteKeys.has(
              `${selectedMovie.mediaCategory}:${selectedMovie.tmdbId}`
            )}
            isOnline={isOnline}
            vidMateScenario={vidMateScenario}
            onVidMateScenarioChange={setVidMateScenario}
            onLaunchVidMate={(q: DownloadMediaQuery) =>
              showToast(`Opened VidMate & copied "${q.title}" for authorized download lookup.`)
            }
            onInstallVidMate={(url: string) =>
              showToast(`Opens official install page (${url}) in Android browser.`)
            }
            onBack={navigateBack}
            onToggleFavourite={() => toggleFavouriteMovie(selectedMovie)}
            onShare={(msg) => showToast(`Share sheet: "${msg}"`)}
            onWatchTrailer={(title) =>
              showToast(`Trailer action: Launches trailer for "${title}" on device.`)
            }
            onOpenWatchUrl={(label) =>
              showToast(`Preview action: Opens ${label} in Android browser.`)
            }
            onSelectRecommendation={(rec) => setSelectedMovie(rec)}
          />
        );
      case 'discoveries':
        return (
          <DiscoveriesScreen
            discoveries={discoveries}
            favouriteKeys={favouriteKeys}
            onOpenRecord={handleOpenDiscovery}
            onToggleFavourite={toggleFavouriteDiscovery}
            onDeleteRecord={(id) => {
              setDiscoveries((prev) => prev.filter((r) => r.id !== id));
              showToast('Removed record from discoveries.');
            }}
            onClearAll={() => {
              setDiscoveries([]);
              showToast('Cleared discovery history.');
            }}
            onExplore={() => navigateTo('search')}
          />
        );
      case 'favourites':
        return (
          <FavouritesScreen
            favourites={favourites}
            onBack={navigateBack}
            onRemoveFavourite={(id) => {
              setFavourites((prev) => prev.filter((f) => f.id !== id));
              showToast('Removed item from Favourites.');
            }}
            onOpenFavourite={handleOpenFavourite}
            onExplore={() => navigateTo('search')}
          />
        );
      case 'search':
        return (
          <SearchExploreScreen
            isOnline={isOnline}
            recentSearches={recentSearches}
            initialQuery={searchSeed.query}
            initialTab={searchSeed.tab}
            onBack={navigateBack}
            onSelectMovie={(movie) => {
              setSelectedMovie(movie);
              navigateTo('movie-details');
            }}
            onSelectMusicTrack={(track) => {
              setSelectedTrack(track);
              navigateTo('music-result');
            }}
            onAddRecentSearch={(q) =>
              setRecentSearches((prev) => [q, ...prev.filter((item) => item !== q)].slice(0, 6))
            }
            onRemoveRecentSearch={(q) =>
              setRecentSearches((prev) => prev.filter((item) => item !== q))
            }
            onClearRecentSearches={() => setRecentSearches([])}
          />
        );
      case 'profile':
        return (
          <ProfileScreen
            user={user}
            discoveriesCount={discoveries.length}
            favouritesCount={favourites.length}
            onNavigate={navigateTo}
            onSignIn={(name, email) => {
              setUser({
                displayName: name,
                email,
                isGuest: false,
                isEmailVerified: true,
                cloudSyncEnabled: true,
              });
              showToast(`Signed in as ${name} (Preview)`);
            }}
            onSignOut={() => {
              setUser({
                displayName: 'Guest Explorer',
                email: null,
                isGuest: true,
                isEmailVerified: false,
                cloudSyncEnabled: false,
              });
              showToast('Returned to Guest Mode.');
            }}
            onToggleCloudSync={(enabled) =>
              setUser((u) => ({ ...u, cloudSyncEnabled: enabled }))
            }
          />
        );
      case 'settings':
        return (
          <SettingsScreen
            settings={settings}
            onBack={navigateBack}
            onChangeTheme={(themeMode: ThemeMode) =>
              setSettings((s) => ({ ...s, themeMode }))
            }
            onToggleNotifications={(notificationsEnabled) =>
              setSettings((s) => ({ ...s, notificationsEnabled }))
            }
            onToggleMicPermission={() =>
              setSettings((s) => ({ ...s, micGranted: !s.micGranted }))
            }
            onToggleCameraPermission={() =>
              setSettings((s) => ({ ...s, cameraGranted: !s.cameraGranted }))
            }
            onManageAccount={() => navigateTo('profile')}
            onClearAllHistory={() => {
              setDiscoveries([]);
              showToast('Cleared discovery history.');
            }}
          />
        );
    }
  };

  return (
    <div className="min-h-dvh bg-[#F3F6FB] dark:bg-[#080D18] text-[#0A1222] dark:text-white flex flex-col overflow-x-hidden">
      {/* Desktop Top Bar (Strictly 3 zones separated by gap-8) */}
      <header className="hidden lg:flex items-center justify-between gap-8 px-8 h-16 border-b border-[#CFDBEE] dark:border-[#23324F] bg-white/85 dark:bg-[#080D18]/90 backdrop-blur-md sticky top-0 z-30">
        {/* Zone 1: Brand Wordmark */}
        <button
          type="button"
          onClick={() => navigateTo('home')}
          className="flex items-center gap-2.5 whitespace-nowrap shrink-0 cursor-pointer"
        >
          <SoundSceneLogo size={30} />
          <span className="text-lg font-bold tracking-tight text-[#0A1222] dark:text-white">
            SoundScene
          </span>
        </button>

        {/* Zone 2: Single-line navigation links */}
        <nav className="flex items-center gap-6 text-sm font-medium">
          {BOTTOM_TAB_ROUTES.map(({ route, label }) => {
            const active = currentRoute === route;
            return (
              <button
                key={route}
                type="button"
                onClick={() => navigateTo(route)}
                className={`whitespace-nowrap shrink-0 py-1 border-b-2 transition-colors cursor-pointer ${
                  active
                    ? 'border-[#258BFF] text-[#0A1222] dark:text-white font-semibold'
                    : 'border-transparent text-slate-600 dark:text-[#9AA8C7] hover:text-[#0A1222] dark:hover:text-white'
                }`}
              >
                {label}
              </button>
            );
          })}
        </nav>

        {/* Zone 3: 1 Primary CTA */}
        <div className="shrink-0">
          <button
            type="button"
            onClick={() => {
              navigateTo('music');
              startMusicRecognitionDemo();
            }}
            className="whitespace-nowrap shrink-0 px-4 py-2 rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-xs font-semibold transition-colors cursor-pointer"
          >
            Identify Song
          </button>
        </div>
      </header>

      {/* Main Content Area: Full mobile app on small screens, centered tablet frame on md, Interactive Preview + Studio Controls on Desktop */}
      <main className="flex-1 w-full md:px-6 lg:max-w-7xl lg:mx-auto lg:px-8 lg:py-8 grid lg:grid-cols-[380px_1fr] xl:grid-cols-[410px_1fr] lg:gap-8 xl:gap-10 items-start">
        {/* Interactive App Viewport */}
        <section
          aria-label="SoundScene Interactive App Viewport"
          className="@container w-full h-dvh md:max-w-3xl md:mx-auto md:my-6 md:h-[calc(100dvh-3rem)] md:max-h-[860px] md:rounded-[28px] md:border md:border-[#CFDBEE] dark:md:border-[#23324F] md:shadow-[0_24px_64px_rgba(8,13,24,0.55)] lg:my-0 lg:max-w-none lg:h-[min(780px,calc(100dvh-8rem))] flex flex-col bg-[#F3F6FB] dark:bg-[#080D18] overflow-hidden relative"
        >
          {/* Mobile-only compact preview controls trigger */}
          <div className="lg:hidden flex items-center justify-end px-4 py-2 border-b border-[#CFDBEE] dark:border-[#23324F] bg-white/80 dark:bg-[#101829]/90 text-xs shrink-0">
            <button
              type="button"
              onClick={() => setMobileControlsOpen(true)}
              className="min-h-[36px] px-2.5 rounded-lg text-[#258BFF] font-semibold inline-flex items-center gap-1.5 shrink-0 cursor-pointer"
            >
              <SlidersHorizontal className="w-3.5 h-3.5" />
              <span>Preview States</span>
            </button>
          </div>

          {/* Scrollable Active Android Screen */}
          <div className="flex-1 overflow-y-auto preview-scroll relative">
            {renderActiveScreen()}
          </div>

          {/* Launch Broken-Glass Shatter Animation */}
          {showLaunchIntro && (
            <LaunchGlassAnimation
              key={introRunKey}
              onComplete={() => setShowLaunchIntro(false)}
            />
          )}

          {/* Toast Feedback Banner inside App Viewport */}
          {toast && (
            <div className="absolute bottom-20 inset-x-4 z-40 rounded-xl bg-[#101829] dark:bg-[#162238] border border-[#258BFF]/50 text-white text-xs px-3.5 py-2.5 shadow-lg flex items-center justify-between gap-2">
              <span className="leading-snug">{toast}</span>
              <button
                type="button"
                onClick={() => setToast(null)}
                aria-label="Dismiss notification"
                className="text-[#9AA8C7] hover:text-white shrink-0 cursor-pointer"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          )}

          {/* Native Material 3 Bottom Navigation Bar */}
          {showBottomBar && (
            <nav
              aria-label="Bottom Navigation"
              className="shrink-0 h-auto min-h-16 py-1 pb-[max(0.25rem,env(safe-area-inset-bottom))] bg-white/95 dark:bg-[#101829]/95 backdrop-blur-md border-t border-[#CFDBEE] dark:border-[#23324F] grid grid-cols-5 items-center px-1"
            >
              {BOTTOM_TAB_ROUTES.map(({ route, label, Icon }) => {
                const active = currentRoute === route;
                return (
                  <button
                    key={route}
                    type="button"
                    onClick={() => navigateTo(route)}
                    className="min-h-[48px] min-w-0 flex flex-col items-center justify-center gap-0.5 cursor-pointer group px-0.5"
                  >
                    <span
                      className={`px-2.5 min-[360px]:px-3 py-1 rounded-full transition-colors ${
                        active
                          ? 'bg-[#258BFF]/16 text-[#258BFF]'
                          : 'text-slate-500 dark:text-[#9AA8C7] group-hover:text-[#0A1222] dark:group-hover:text-white'
                      }`}
                    >
                      <Icon className="w-5 h-5" />
                    </span>
                    <span
                      className={`text-[10px] tracking-tight whitespace-nowrap max-w-full truncate ${
                        active
                          ? 'font-bold text-[#258BFF]'
                          : 'font-medium text-slate-500 dark:text-[#9AA8C7]'
                      }`}
                    >
                      {label}
                    </span>
                  </button>
                );
              })}
            </nav>
          )}
        </section>

        {/* Desktop Interactive Review & State Controls Panel */}
        <aside className="hidden lg:flex flex-col gap-6 pt-2">
          <div className="space-y-2">
            <h1 className="text-3xl font-bold tracking-tight text-[#0A1222] dark:text-white text-balance">
              SoundScene Android UI Preview
            </h1>
            <p className="text-sm text-slate-600 dark:text-[#9AA8C7] max-w-2xl leading-relaxed">
              Navigate directly through every screen, simulate recognition states, and review visual
              craft before exporting the native Kotlin Jetpack Compose Android Studio project.
              Sample music, movie, and camera results are explicitly marked as preview data.
            </p>
          </div>

          {/* Screen Switcher */}
          <div className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-5 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-bold text-[#0A1222] dark:text-white">
                Screen Navigator
              </h2>
              <span className="text-xs text-slate-500 dark:text-[#9AA8C7]">
                12 Compose Screens
              </span>
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-3 xl:grid-cols-4 gap-2">
              {INSPECTOR_SCREENS.map(({ route, label }) => {
                const active = currentRoute === route;
                return (
                  <button
                    key={route}
                    type="button"
                    onClick={() => navigateTo(route)}
                    className={`min-h-[40px] px-3 rounded-xl border text-xs font-semibold transition-colors whitespace-nowrap truncate cursor-pointer ${
                      active
                        ? 'bg-[#258BFF] border-[#258BFF] text-white'
                        : 'bg-[#F3F6FB] dark:bg-[#162238] border-[#CFDBEE] dark:border-[#23324F] text-[#0A1222] dark:text-white hover:border-[#258BFF]/60'
                    }`}
                  >
                    {label}
                  </button>
                );
              })}
            </div>
          </div>

          {/* State Simulator */}
          <div className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-5 space-y-4">
            <h2 className="text-sm font-bold text-[#0A1222] dark:text-white">
              Interactive State Simulator
            </h2>

            <div className="space-y-2">
              <p className="text-xs font-medium text-slate-600 dark:text-[#9AA8C7]">
                Music Recognition States
              </p>
              <div className="flex flex-wrap gap-2">
                {(
                  [
                    ['idle', 'Idle'],
                    ['listening', 'Listening'],
                    ['matching', 'Loading'],
                    ['no-match', 'Song Not Found'],
                    ['config-required', 'Provider Not Configured'],
                    ['error', 'Error'],
                  ] as const
                ).map(([phase, label]) => (
                  <button
                    key={phase}
                    type="button"
                    onClick={() => {
                      clearTimer();
                      setSettings((s) => ({ ...s, micGranted: true }));
                      setMusicPhase(phase);
                      navigateTo('music');
                    }}
                    className={`min-h-[38px] px-3 rounded-lg border text-xs font-medium cursor-pointer transition-colors ${
                      currentRoute === 'music' && musicPhase === phase
                        ? 'bg-[#258BFF] border-[#258BFF] text-white'
                        : 'bg-[#F3F6FB] dark:bg-[#162238] border-[#CFDBEE] dark:border-[#23324F] text-[#0A1222] dark:text-white hover:border-[#258BFF]'
                    }`}
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>

            <div className="space-y-2">
              <p className="text-xs font-medium text-slate-600 dark:text-[#9AA8C7]">
                Movie Recognition States
              </p>
              <div className="flex flex-wrap gap-2">
                {(
                  [
                    ['hub', 'Options Hub'],
                    ['camera', 'Camera Viewfinder'],
                    ['recording-audio', 'Dialogue Listening'],
                    ['analyzing', 'Loading / Matching'],
                    ['error', 'Error'],
                  ] as const
                ).map(([phase, label]) => (
                  <button
                    key={phase}
                    type="button"
                    onClick={() => {
                      clearTimer();
                      setSettings((s) => ({ ...s, cameraGranted: true, micGranted: true }));
                      setMoviePhase(phase);
                      navigateTo('movies');
                    }}
                    className={`min-h-[38px] px-3 rounded-lg border text-xs font-medium cursor-pointer transition-colors ${
                      currentRoute === 'movies' && moviePhase === phase
                        ? 'bg-[#258BFF] border-[#258BFF] text-white'
                        : 'bg-[#F3F6FB] dark:bg-[#162238] border-[#CFDBEE] dark:border-[#23324F] text-[#0A1222] dark:text-white hover:border-[#258BFF]'
                    }`}
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>

            <div className="space-y-2">
              <p className="text-xs font-medium text-slate-600 dark:text-[#9AA8C7]">
                VidMate Download Integration States
              </p>
              <div className="flex flex-wrap gap-2">
                {(
                  [
                    ['unsupported-api', 'Real Check (Unsupported API)'],
                    ['available-demo', 'Available (Demo)'],
                    ['unavailable', 'Not Found'],
                    ['not-installed', 'Not Installed'],
                    ['error', 'Launch Error'],
                  ] as const
                ).map(([scenarioKey, label]) => (
                  <button
                    key={scenarioKey}
                    type="button"
                    onClick={() => {
                      setVidMateScenario(scenarioKey);
                      if (
                        currentRoute !== 'music-result' &&
                        currentRoute !== 'movie-result' &&
                        currentRoute !== 'movie-details'
                      ) {
                        navigateTo('music-result');
                      }
                    }}
                    className={`min-h-[38px] px-3 rounded-lg border text-xs font-medium cursor-pointer transition-colors ${
                      vidMateScenario === scenarioKey
                        ? 'bg-[#258BFF] border-[#258BFF] text-white'
                        : 'bg-[#F3F6FB] dark:bg-[#162238] border-[#CFDBEE] dark:border-[#23324F] text-[#0A1222] dark:text-white hover:border-[#258BFF]'
                    }`}
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>

            <div className="pt-2 border-t border-[#CFDBEE]/60 dark:border-[#23324F]/60 flex flex-wrap gap-2.5">
              <button
                type="button"
                onClick={() =>
                  setSettings((s) => ({
                    ...s,
                    themeMode: resolvedDark ? 'LIGHT' : 'DARK',
                  }))
                }
                className="min-h-[40px] px-3.5 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] bg-[#F3F6FB] dark:bg-[#162238] text-xs font-semibold inline-flex items-center gap-2 cursor-pointer"
              >
                {resolvedDark ? <Sun className="w-4 h-4 text-[#FFB020]" /> : <Moon className="w-4 h-4 text-[#258BFF]" />}
                <span>{resolvedDark ? 'Switch to Light Theme' : 'Switch to Dark Theme'}</span>
              </button>

              <button
                type="button"
                onClick={() => setIsOnline((o) => !o)}
                className="min-h-[40px] px-3.5 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] bg-[#F3F6FB] dark:bg-[#162238] text-xs font-semibold inline-flex items-center gap-2 cursor-pointer"
              >
                {isOnline ? (
                  <WifiOff className="w-4 h-4 text-[#FFB020]" />
                ) : (
                  <Wifi className="w-4 h-4 text-[#2ED573]" />
                )}
                <span>{isOnline ? 'Simulate Offline Mode' : 'Restore Online Mode'}</span>
              </button>

              <button
                type="button"
                onClick={resetPreviewData}
                className="min-h-[40px] px-3.5 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] bg-[#F3F6FB] dark:bg-[#162238] text-xs font-semibold inline-flex items-center gap-2 cursor-pointer"
              >
                <RotateCcw className="w-4 h-4 text-[#258BFF]" />
                <span>Reset Sample Data</span>
              </button>

              <button
                type="button"
                onClick={() => {
                  setIntroRunKey((k) => k + 1);
                  setShowLaunchIntro(true);
                }}
                className="min-h-[40px] px-3.5 rounded-xl border border-[#258BFF]/40 bg-[#258BFF]/10 text-[#258BFF] dark:text-[#40D9FF] text-xs font-semibold inline-flex items-center gap-2 cursor-pointer"
              >
                <span>Replay Intro Burst</span>
              </button>
            </div>
          </div>

          {/* Native Android Code Reference */}
          <div className="rounded-2xl bg-white dark:bg-[#101829] border border-[#CFDBEE] dark:border-[#23324F] p-5 space-y-2">
            <div className="flex items-center gap-2 text-xs font-semibold text-[#258BFF] dark:text-[#40D9FF]">
              <Compass className="w-4 h-4" />
              <span>Native Android Source Mapping</span>
            </div>
            <p className="text-sm font-mono font-semibold text-[#0A1222] dark:text-white break-all">
              {sourceMeta.file}
            </p>
            <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
              ViewModel: {sourceMeta.viewModel} · {sourceMeta.summary}
            </p>
          </div>
        </aside>
      </main>

      {/* Mobile Bottom Sheet for State Controls */}
      {mobileControlsOpen && (
        <div className="lg:hidden fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-end justify-center">
          <div className="w-full max-w-xl mx-auto max-h-[85dvh] overflow-y-auto rounded-t-3xl bg-white dark:bg-[#101829] border-t border-[#CFDBEE] dark:border-[#23324F] p-5 pb-[max(1.25rem,env(safe-area-inset-bottom))] space-y-4">
            <div className="w-10 h-1.5 bg-slate-300 dark:bg-[#23324F] rounded-full mx-auto" />
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-[#0A1222] dark:text-white">
                Preview Controls
              </h2>
              <button
                type="button"
                onClick={() => setMobileControlsOpen(false)}
                className="min-h-[40px] px-3 text-xs font-semibold text-[#258BFF] cursor-pointer"
              >
                Done
              </button>
            </div>

            <div className="grid grid-cols-2 min-[380px]:grid-cols-3 gap-2">
              {INSPECTOR_SCREENS.map(({ route, label }) => (
                <button
                  key={route}
                  type="button"
                  onClick={() => {
                    navigateTo(route);
                    setMobileControlsOpen(false);
                  }}
                  className={`min-h-[40px] px-2 rounded-xl border text-xs font-semibold truncate cursor-pointer ${
                    currentRoute === route
                      ? 'bg-[#258BFF] border-[#258BFF] text-white'
                      : 'bg-[#F3F6FB] dark:bg-[#162238] border-[#CFDBEE] dark:border-[#23324F] text-[#0A1222] dark:text-white'
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>

            <div className="space-y-1.5 pt-2 border-t border-[#CFDBEE] dark:border-[#23324F]">
              <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-600 dark:text-[#9AA8C7]">
                VidMate Download States
              </p>
              <div className="flex flex-wrap gap-1.5">
                {(
                  [
                    ['unsupported-api', 'Real Check'],
                    ['available-demo', 'Available Demo'],
                    ['unavailable', 'Not Found'],
                    ['not-installed', 'Not Installed'],
                    ['error', 'Launch Error'],
                  ] as const
                ).map(([scenarioKey, label]) => (
                  <button
                    key={scenarioKey}
                    type="button"
                    onClick={() => {
                      setVidMateScenario(scenarioKey);
                      if (
                        currentRoute !== 'music-result' &&
                        currentRoute !== 'movie-result' &&
                        currentRoute !== 'movie-details'
                      ) {
                        navigateTo('music-result');
                      }
                      setMobileControlsOpen(false);
                    }}
                    className={`min-h-[38px] px-2.5 rounded-xl border text-xs font-semibold whitespace-nowrap cursor-pointer ${
                      vidMateScenario === scenarioKey
                        ? 'bg-[#258BFF] border-[#258BFF] text-white'
                        : 'bg-[#F3F6FB] dark:bg-[#162238] border-[#CFDBEE] dark:border-[#23324F] text-[#0A1222] dark:text-white'
                    }`}
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>

            <div className="flex flex-wrap gap-2 pt-2 border-t border-[#CFDBEE] dark:border-[#23324F]">
              <button
                type="button"
                onClick={() => setIsOnline((o) => !o)}
                className="min-h-[40px] px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold cursor-pointer"
              >
                {isOnline ? 'Go Offline' : 'Go Online'}
              </button>
              <button
                type="button"
                onClick={() =>
                  setSettings((s) => ({
                    ...s,
                    themeMode: resolvedDark ? 'LIGHT' : 'DARK',
                  }))
                }
                className="min-h-[40px] px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold cursor-pointer"
              >
                {resolvedDark ? 'Light Theme' : 'Dark Theme'}
              </button>
              <button
                type="button"
                onClick={() => {
                  resetPreviewData();
                  setMobileControlsOpen(false);
                }}
                className="min-h-[40px] px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold cursor-pointer"
              >
                Reset Sample Data
              </button>
              <button
                type="button"
                onClick={() => {
                  setMobileControlsOpen(false);
                  setIntroRunKey((k) => k + 1);
                  setShowLaunchIntro(true);
                }}
                className="min-h-[40px] px-3 rounded-xl border border-[#258BFF]/40 bg-[#258BFF]/10 text-[#258BFF] dark:text-[#40D9FF] text-xs font-semibold cursor-pointer"
              >
                Replay Intro Burst
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
