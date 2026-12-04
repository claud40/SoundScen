import {
  DiscoveryRecord,
  FavouriteItem,
  MovieMedia,
  MovieRecognitionResult,
  MusicTrack,
} from '../types/soundscene';

const NOW = Date.now();
const HOUR = 3_600_000;
const DAY = 86_400_000;

export const SAMPLE_CAMERA_SCENE_URL =
  '/src/assets/images/scene_camera_capture_1796327166919.jpg';

export const SAMPLE_MUSIC_TRACKS: MusicTrack[] = [
  {
    id: 'track_midnight_echo',
    title: 'Midnight Echoes',
    artist: 'Vespera & The Currents',
    album: 'Blue Horizon Sessions',
    artworkUrl: '/src/assets/images/album_midnight_echo_1796327166099.jpg',
    paletteSeed: ['#1761CC', '#0F2544'],
    releaseDate: '2025-09-14',
    genre: 'Electronic Synthwave',
    lyricsNote:
      'Sample preview metadata. Licensed lyrics appear when returned by an authorised music metadata partner.',
    externalLinks: [
      { provider: 'Apple Music', url: 'https://music.apple.com' },
      { provider: 'Spotify', url: 'https://open.spotify.com' },
    ],
    isrc: 'SAMPLE-US-SS1-25-00104',
    confidence: 'CONFIRMED',
    recognisedAtMillis: NOW - 2 * HOUR,
    isSampleData: true,
  },
  {
    id: 'track_amber_horizon',
    title: 'Amber Turntable',
    artist: 'Julian Mercer',
    album: 'Analog Tape No. 4',
    artworkUrl: '/src/assets/images/album_amber_horizon_1796327166611.jpg',
    paletteSeed: ['#8C4A1F', '#1C1410'],
    releaseDate: '2024-11-02',
    genre: 'Indie Soul',
    lyricsNote:
      'Sample preview metadata. Tap Listen Externally in the exported Android app to open the track directly on your preferred music app.',
    externalLinks: [
      { provider: 'Apple Music', url: 'https://music.apple.com' },
      { provider: 'YouTube Music', url: 'https://music.youtube.com' },
    ],
    isrc: 'SAMPLE-GB-SS2-24-00819',
    confidence: 'CONFIRMED',
    recognisedAtMillis: NOW - 1 * DAY,
    isSampleData: true,
  },
  {
    id: 'track_cobalt_pulse',
    title: 'Cobalt Pulse',
    artist: 'Nadia Solis',
    album: 'Night Drive EP',
    paletteSeed: ['#258BFF', '#0A1A36'],
    releaseDate: '2025-04-21',
    genre: 'Melodic House',
    lyricsNote:
      'Sample preview track. No external audio credentials are required during UI preview.',
    externalLinks: [{ provider: 'Spotify', url: 'https://open.spotify.com' }],
    isrc: 'SAMPLE-DE-SS3-25-00412',
    confidence: 'PROBABLE',
    recognisedAtMillis: NOW - 3 * DAY,
    isSampleData: true,
  },
];

export const SAMPLE_MOVIES: MovieMedia[] = [
  {
    tmdbId: 90101,
    mediaCategory: 'MOVIE',
    title: 'Orbital Silence',
    releaseYear: '2025',
    genres: ['Sci-Fi', 'Thriller', 'Mystery'],
    overview:
      'After an unexplained signal interrupts a deep-orbit observatory above a ringed ice giant, flight engineer Elena Vance must reconstruct the final six minutes of telemetry before atmospheric reentry.',
    posterUrl: '/src/assets/images/poster_orbital_silence_1796327165904.jpg',
    paletteSeed: ['#1B5ED6', '#0A152C'],
    voteAverage: 8.4,
    runtimeMinutes: 128,
    director: 'Claire Lindqvist',
    cast: [
      { id: 1, name: 'Maya Thorne', character: 'Elena Vance' },
      { id: 2, name: 'Kenji Sato', character: 'Commander Park' },
      { id: 3, name: 'Arthur Pendelton', character: 'Dr. Lind' },
      { id: 4, name: 'Sofia Navarro', character: 'Flight Control' },
    ],
    trailerUrl: 'https://www.youtube.com',
    watchAvailability: {
      region: 'US',
      watchPageUrl: 'https://www.themoviedb.org/',
      providers: [
        { providerId: 8, providerName: 'Netflix', accessType: 'STREAM' },
        { providerId: 350, providerName: 'Apple TV', accessType: 'RENT' },
        { providerId: 10, providerName: 'Amazon Video', accessType: 'BUY' },
      ],
    },
    isSampleData: true,
  },
  {
    tmdbId: 90102,
    mediaCategory: 'MOVIE',
    title: 'Harbor Nocturne',
    releaseYear: '2024',
    genres: ['Crime', 'Drama', 'Noir'],
    overview:
      'During a relentless winter storm along a northern port city, an acoustic archivist uncovers a tape fragment linking a maritime disappearance to a decades-old shipping syndicate.',
    posterUrl: '/src/assets/images/poster_harbor_nocturne_1796327167280.jpg',
    paletteSeed: ['#1E4B8F', '#0B1324'],
    voteAverage: 7.9,
    runtimeMinutes: 114,
    director: 'Tomasz Kowalski',
    cast: [
      { id: 5, name: 'Daniel Reyes', character: 'Inspector Holm' },
      { id: 6, name: 'Freja Lind', character: 'Clara Weiss' },
      { id: 7, name: 'Marcus Sterling', character: 'Captain Hale' },
    ],
    trailerUrl: 'https://www.youtube.com',
    watchAvailability: {
      region: 'US',
      watchPageUrl: 'https://www.themoviedb.org/',
      providers: [
        { providerId: 350, providerName: 'Apple TV', accessType: 'RENT' },
        { providerId: 3, providerName: 'Google Play Movies', accessType: 'BUY' },
      ],
    },
    isSampleData: true,
  },
  {
    tmdbId: 90201,
    mediaCategory: 'TV',
    title: 'Frequency Zero',
    releaseYear: '2025',
    genres: ['Sci-Fi', 'Drama'],
    overview:
      'A small coastal telemetry crew begins intercepting broadcasts from events that have not yet occurred, forcing them to decide whether to intervene.',
    paletteSeed: ['#1E7A9C', '#0A1C2E'],
    voteAverage: 8.2,
    numberOfSeasons: 2,
    director: 'Nora Takahashi',
    cast: [
      { id: 8, name: 'Hannah Brooks', character: 'Dr. Mara Chen' },
      { id: 9, name: 'Liam O’Connor', character: 'Owen Reid' },
    ],
    trailerUrl: 'https://www.youtube.com',
    isSampleData: true,
  },
  {
    tmdbId: 90103,
    mediaCategory: 'MOVIE',
    title: 'Glass Meridian',
    releaseYear: '2023',
    genres: ['Mystery', 'Adventure'],
    overview:
      'An architectural photographer tracking lost modernist pavilions across Iceland discovers identical coordinates etched beneath three abandoned observatories.',
    paletteSeed: ['#31589B', '#111A2B'],
    voteAverage: 7.6,
    runtimeMinutes: 109,
    director: 'Henrik Solberg',
    cast: [
      { id: 10, name: 'Elena Rostova', character: 'Astrid' },
      { id: 11, name: 'Jonah Vance', character: 'Soren' },
    ],
    isSampleData: true,
  },
];

export const SAMPLE_AUDIO_MOVIE_RESULT: MovieRecognitionResult = {
  method: 'MOVIE_AUDIO',
  overallConfidence: 'PROBABLE',
  summaryNote:
    'Sample preview match from simulated spoken dialogue and orchestral score cues paired with TMDB metadata.',
  transcript: 'Telemetry lock is drifting past the outer ring—switch to manual guidance now.',
  detectedClues: [
    'Spacecraft alarm chime',
    'Male & female cockpit dialogue',
    'Low-frequency analog synth score',
  ],
  candidates: [
    {
      media: SAMPLE_MOVIES[0],
      confidence: 'PROBABLE',
      matchReason:
        'Dialogue references orbital ring telemetry alongside matching synth-brass cue.',
    },
    {
      media: SAMPLE_MOVIES[2],
      confidence: 'AI_ASSISTED_POSSIBLE',
      matchReason:
        'Similar telemetry terminology and atmospheric score motif in Season 1 Episode 4.',
    },
  ],
  recognisedAtMillis: NOW - 4 * HOUR,
  isSampleData: true,
};

export const SAMPLE_VISUAL_MOVIE_RESULT: MovieRecognitionResult = {
  method: 'MOVIE_VISUAL',
  overallConfidence: 'AI_ASSISTED_POSSIBLE',
  summaryNote:
    'Sample preview match from captured scene frame analysis. Real device scans route frames securely through Gemini & TMDB.',
  detectedClues: [
    'Cockpit observation window',
    'Illuminated ringed blue planet',
    'Holographic orbital telemetry HUD',
  ],
  candidates: [
    {
      media: SAMPLE_MOVIES[0],
      confidence: 'AI_ASSISTED_POSSIBLE',
      matchReason:
        'Visual frame closely matches the third-act observation deck sequence in Orbital Silence.',
    },
    {
      media: SAMPLE_MOVIES[2],
      confidence: 'AI_ASSISTED_POSSIBLE',
      matchReason: 'Secondary thematic visual match for sci-fi telemetry console.',
    },
  ],
  recognisedAtMillis: NOW,
  isSampleData: true,
};

export const INITIAL_DISCOVERIES: DiscoveryRecord[] = [
  {
    id: 'disc_1',
    mediaCategory: 'MUSIC',
    recognitionMethod: 'AUDIO_FINGERPRINT',
    confidence: 'CONFIRMED',
    title: SAMPLE_MUSIC_TRACKS[0].title,
    subtitle: SAMPLE_MUSIC_TRACKS[0].artist,
    artworkUrl: SAMPLE_MUSIC_TRACKS[0].artworkUrl,
    paletteSeed: SAMPLE_MUSIC_TRACKS[0].paletteSeed,
    externalId: SAMPLE_MUSIC_TRACKS[0].id,
    releaseYear: '2025',
    recognisedAtMillis: NOW - 2 * HOUR,
    isSampleData: true,
  },
  {
    id: 'disc_2',
    mediaCategory: 'MOVIE',
    recognitionMethod: 'MOVIE_VISUAL',
    confidence: 'AI_ASSISTED_POSSIBLE',
    title: SAMPLE_MOVIES[0].title,
    subtitle: SAMPLE_MOVIES[0].genres.join(' · '),
    artworkUrl: SAMPLE_MOVIES[0].posterUrl,
    paletteSeed: SAMPLE_MOVIES[0].paletteSeed,
    externalId: String(SAMPLE_MOVIES[0].tmdbId),
    releaseYear: SAMPLE_MOVIES[0].releaseYear,
    recognisedAtMillis: NOW - 6 * HOUR,
    isSampleData: true,
  },
  {
    id: 'disc_3',
    mediaCategory: 'MUSIC',
    recognitionMethod: 'AUDIO_FINGERPRINT',
    confidence: 'CONFIRMED',
    title: SAMPLE_MUSIC_TRACKS[1].title,
    subtitle: SAMPLE_MUSIC_TRACKS[1].artist,
    artworkUrl: SAMPLE_MUSIC_TRACKS[1].artworkUrl,
    paletteSeed: SAMPLE_MUSIC_TRACKS[1].paletteSeed,
    externalId: SAMPLE_MUSIC_TRACKS[1].id,
    releaseYear: '2024',
    recognisedAtMillis: NOW - 1 * DAY,
    isSampleData: true,
  },
  {
    id: 'disc_4',
    mediaCategory: 'MOVIE',
    recognitionMethod: 'MOVIE_AUDIO',
    confidence: 'PROBABLE',
    title: SAMPLE_MOVIES[1].title,
    subtitle: SAMPLE_MOVIES[1].genres.join(' · '),
    artworkUrl: SAMPLE_MOVIES[1].posterUrl,
    paletteSeed: SAMPLE_MOVIES[1].paletteSeed,
    externalId: String(SAMPLE_MOVIES[1].tmdbId),
    releaseYear: SAMPLE_MOVIES[1].releaseYear,
    recognisedAtMillis: NOW - 2 * DAY,
    isSampleData: true,
  },
];

export const INITIAL_FAVOURITES: FavouriteItem[] = [
  {
    id: 'fav_music_1',
    mediaCategory: 'MUSIC',
    title: SAMPLE_MUSIC_TRACKS[0].title,
    subtitle: SAMPLE_MUSIC_TRACKS[0].artist,
    artworkUrl: SAMPLE_MUSIC_TRACKS[0].artworkUrl,
    paletteSeed: SAMPLE_MUSIC_TRACKS[0].paletteSeed,
    externalId: SAMPLE_MUSIC_TRACKS[0].id,
    releaseYear: '2025',
    addedAtMillis: NOW - 1 * HOUR,
  },
  {
    id: 'fav_movie_1',
    mediaCategory: 'MOVIE',
    title: SAMPLE_MOVIES[0].title,
    subtitle: SAMPLE_MOVIES[0].genres.join(' · '),
    artworkUrl: SAMPLE_MOVIES[0].posterUrl,
    paletteSeed: SAMPLE_MOVIES[0].paletteSeed,
    externalId: String(SAMPLE_MOVIES[0].tmdbId),
    releaseYear: SAMPLE_MOVIES[0].releaseYear,
    addedAtMillis: NOW - 5 * HOUR,
  },
];

export const INITIAL_RECENT_SEARCHES = [
  'Orbital Silence',
  'Midnight Echoes',
  'Harbor Nocturne',
];

export const SCREEN_SOURCE_MAP: Record<
  string,
  { file: string; viewModel: string; summary: string }
> = {
  onboarding: {
    file: 'ui/screens/onboarding/OnboardingScreen.kt',
    viewModel: 'SettingsRepository',
    summary: '3-step introduction, permission overview, and instant Guest Mode entry.',
  },
  home: {
    file: 'ui/screens/home/HomeScreen.kt',
    viewModel: 'HomeViewModel',
    summary: 'Hero recognition orb, quick Music & Movie launchers, Favourites bar, and Recent Discoveries.',
  },
  music: {
    file: 'ui/screens/music/MusicRecognitionScreen.kt',
    viewModel: 'MusicRecognitionViewModel',
    summary: 'Live AudioRecord waveform, multi-ring pulse orb, permission rationale, and independent backend fingerprinting.',
  },
  movies: {
    file: 'ui/screens/movie/MovieRecognitionScreen.kt',
    viewModel: 'MovieRecognitionViewModel',
    summary: 'Audio dialogue & CameraX visual scene capture with 1–4 frame strip and gallery picker.',
  },
  'music-result': {
    file: 'ui/screens/music/MusicResultScreen.kt',
    viewModel: 'MusicRecognitionViewModel',
    summary: 'Album art hero, confidence indicator, external listening links, favourite/share, and lyrics note.',
  },
  'movie-result': {
    file: 'ui/screens/movie/MovieResultScreen.kt',
    viewModel: 'MovieResultViewModel',
    summary: 'Confidence-labeled TMDB candidates with cast, genres, overview, trailer, and favourite actions.',
  },
  'movie-details': {
    file: 'ui/screens/movie/MovieDetailsScreen.kt',
    viewModel: 'MovieDetailsViewModel',
    summary: 'Full TMDB backdrop, overlapping poster, cast list, recommendations, and trailer action.',
  },
  discoveries: {
    file: 'ui/screens/discoveries/DiscoveriesScreen.kt',
    viewModel: 'DiscoveriesViewModel',
    summary: 'Offline Room history with live search, All/Music/Movies filtering, and item deletion.',
  },
  favourites: {
    file: 'ui/screens/favourites/FavouritesScreen.kt',
    viewModel: 'FavouritesViewModel',
    summary: 'Saved songs, movies, and TV shows synced with local storage and optional Cloud Sync.',
  },
  search: {
    file: 'ui/screens/search/SearchExploreScreen.kt',
    viewModel: 'SearchExploreViewModel',
    summary: 'Multi-category media search, removable search history, trending & popular TMDB feeds.',
  },
  profile: {
    file: 'ui/screens/profile/ProfileScreen.kt',
    viewModel: 'ProfileViewModel',
    summary: 'Guest/Firebase user stats, Email/Google sign-in, email verification, and Firestore sync.',
  },
  settings: {
    file: 'ui/screens/settings/SettingsScreen.kt',
    viewModel: 'SettingsViewModel',
    summary: 'Theme selector, notification preference, microphone/camera permission states, and legal info.',
  },
};
