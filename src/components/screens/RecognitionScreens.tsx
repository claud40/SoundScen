import React, { useEffect } from 'react';
import {
  ArrowLeft,
  Camera,
  Check,
  ImagePlus,
  Info,
  Mic,
  Music2,
  RefreshCw,
  Search,
  X,
} from 'lucide-react';
import { SAMPLE_CAMERA_SCENE_URL } from '../../data/sampleCatalog';
import { MovieScanPhase, MusicScanPhase } from '../../types/soundscene';
import {
  EmptyStateView,
  ErrorStateView,
  LoadingStateView,
  OfflineBanner,
  PermissionRationaleCard,
  RecognitionOrbButton,
  SampleNoticeInline,
  WaveformVisualizer,
} from '../BrandVisuals';

interface MusicRecognitionScreenProps {
  phase: MusicScanPhase;
  elapsedSeconds: number;
  micGranted: boolean;
  isOnline: boolean;
  onStartListening: () => void;
  onCancelListening: () => void;
  onGrantMic: () => void;
  onOpenSearch: () => void;
  onPhaseChange: (phase: MusicScanPhase) => void;
}

export function MusicRecognitionScreen({
  phase,
  elapsedSeconds,
  micGranted,
  isOnline,
  onStartListening,
  onCancelListening,
  onGrantMic,
  onOpenSearch,
  onPhaseChange,
}: MusicRecognitionScreenProps) {
  useEffect(() => {
    // Allow user to abort via cancel button
  }, [phase]);

  const effectivePhase: MusicScanPhase = !micGranted && phase === 'idle' ? 'permission-denied' : phase;

  return (
    <div className="flex flex-col min-h-full bg-[radial-gradient(circle_at_top,rgba(37,139,255,0.10),transparent_48%)]">
      {!isOnline && <OfflineBanner />}

      <div className="px-4 min-[360px]:px-5 @md:px-7 pt-6 pb-8 flex flex-col items-center text-center flex-1">
        <h1 className="text-2xl font-bold text-[#0A1222] dark:text-white">Identify Music</h1>
        <p className="text-sm text-slate-600 dark:text-[#9AA8C7] mt-1.5 max-w-xs">
          Hold your device near the audio source to identify songs with SoundScene acoustic recognition.
        </p>

        <div className="my-auto w-full max-w-md py-4 min-[380px]:py-6 flex flex-col items-center">
          {effectivePhase === 'permission-denied' && (
            <PermissionRationaleCard
              title="Microphone Access Needed"
              explanation="SoundScene records a short, temporary audio sample only when you tap Listen so it can fingerprint and identify the song."
              onGrant={onGrantMic}
            />
          )}

          {effectivePhase === 'idle' && (
            <>
              <RecognitionOrbButton
                icon={<Mic className="w-10 h-10 min-[380px]:w-12 min-[380px]:h-12" />}
                label="Tap to Identify Music"
                isActive={false}
                onClick={onStartListening}
                sizeClass="w-28 h-28 min-[380px]:w-36 min-[380px]:h-36"
              />
              <div className="mt-2">
                <WaveformVisualizer isListening={false} />
              </div>
              <p className="text-base font-semibold text-[#0A1222] dark:text-white mt-4">
                Tap the microphone to listen
              </p>
              <p className="text-xs text-slate-600 dark:text-[#9AA8C7] mt-1">
                Works best within a few feet of speakers
              </p>
              <div className="mt-4">
                <SampleNoticeInline />
              </div>
              <button
                type="button"
                onClick={onOpenSearch}
                className="mt-4 min-h-[42px] px-4 py-2 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] bg-white dark:bg-[#101829] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center gap-2 hover:border-[#258BFF] transition-colors cursor-pointer"
              >
                <Search className="w-4 h-4 text-[#258BFF] dark:text-[#40D9FF]" />
                <span>Search Music Manually</span>
              </button>
            </>
          )}

          {effectivePhase === 'listening' && (
            <>
              <RecognitionOrbButton
                icon={<Mic className="w-10 h-10 min-[380px]:w-12 min-[380px]:h-12" />}
                label="Listening for music"
                isActive={true}
                onClick={() => {}}
                sizeClass="w-28 h-28 min-[380px]:w-36 min-[380px]:h-36"
              />
              <div className="mt-2">
                <WaveformVisualizer isListening={true} />
              </div>
              <p className="mt-4 text-base font-semibold text-[#258BFF] dark:text-[#40D9FF] tabular-nums">
                Listening… {elapsedSeconds}s
              </p>
              <p className="text-xs text-slate-600 dark:text-[#9AA8C7] mt-1">
                Analyzing live acoustic signature (sample simulation)
              </p>
              <button
                type="button"
                onClick={onCancelListening}
                className="mt-6 min-h-[44px] px-5 py-2.5 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] bg-white dark:bg-[#101829] text-sm font-medium text-[#0A1222] dark:text-white inline-flex items-center gap-2 hover:border-[#258BFF] transition-colors cursor-pointer"
              >
                <X className="w-4 h-4" />
                <span>Cancel Recognition</span>
              </button>
            </>
          )}

          {effectivePhase === 'matching' && (
            <>
              <LoadingStateView message="Matching audio fingerprint against catalog…" />
              <button
                type="button"
                onClick={onCancelListening}
                className="min-h-[44px] px-5 py-2 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-sm font-medium text-[#0A1222] dark:text-white cursor-pointer"
              >
                Cancel
              </button>
            </>
          )}

          {effectivePhase === 'no-match' && (
            <div className="w-full space-y-3">
              <EmptyStateView
                icon={<Music2 className="w-8 h-8" />}
                title="Song Not Found"
                subtitle="No clear match was returned for this sample clip. Move closer to the audio source or search manually."
                actionLabel="Try Again"
                onAction={onStartListening}
              />
              <button
                type="button"
                onClick={onOpenSearch}
                className="min-h-[44px] px-4 py-2 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-sm font-medium text-[#0A1222] dark:text-white inline-flex items-center gap-2 cursor-pointer"
              >
                <Search className="w-4 h-4" />
                <span>Search Song Manually</span>
              </button>
            </div>
          )}

          {effectivePhase === 'config-required' && (
            <div className="w-full rounded-2xl bg-white dark:bg-[#101829] border border-[#40D9FF]/35 p-5 text-center">
              <Info className="w-8 h-8 text-[#40D9FF] mx-auto mb-3" />
              <h3 className="text-lg font-bold text-[#0A1222] dark:text-white mb-2">
                Music Recognition Setup Required
              </h3>
              <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed mb-5">
                Configure an independent backend audio fingerprinting provider (AUDD_API_TOKEN or
                ACRCloud keys in backend/.env) for live microphone matching. In this preview you can
                run sample recognition or search songs directly.
              </p>
              <div className="flex flex-col min-[340px]:flex-row gap-2.5">
                <button
                  type="button"
                  onClick={onOpenSearch}
                  className="flex-1 min-h-[44px] px-3 rounded-xl bg-[#258BFF] text-white text-xs font-semibold inline-flex items-center justify-center gap-1.5 whitespace-nowrap cursor-pointer"
                >
                  <Search className="w-4 h-4 shrink-0" />
                  <span>Search Music</span>
                </button>
                <button
                  type="button"
                  onClick={onStartListening}
                  className="flex-1 min-h-[44px] px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-1.5 whitespace-nowrap cursor-pointer"
                >
                  <RefreshCw className="w-4 h-4 shrink-0" />
                  <span>Run Sample</span>
                </button>
              </div>
            </div>
          )}

          {effectivePhase === 'error' && (
            <div className="w-full">
              <ErrorStateView
                message="Could not reach the recognition service. Check your connection or try a sample scan."
                onRetry={() => onPhaseChange('idle')}
              />
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

interface MovieRecognitionScreenProps {
  phase: MovieScanPhase;
  elapsedSeconds: number;
  capturedFrames: string[];
  cameraGranted: boolean;
  micGranted: boolean;
  isOnline: boolean;
  onStartAudioRecognition: () => void;
  onOpenCamera: () => void;
  onCloseCamera: () => void;
  onCaptureSampleFrame: () => void;
  onRemoveFrame: (index: number) => void;
  onClearFrames: () => void;
  onAnalyzeFrames: () => void;
  onCancel: () => void;
  onGrantCamera: () => void;
  onGrantMic: () => void;
}

export function MovieRecognitionScreen({
  phase,
  elapsedSeconds,
  capturedFrames,
  cameraGranted,
  micGranted,
  isOnline,
  onStartAudioRecognition,
  onOpenCamera,
  onCloseCamera,
  onCaptureSampleFrame,
  onRemoveFrame,
  onClearFrames,
  onAnalyzeFrames,
  onCancel,
  onGrantCamera,
  onGrantMic,
}: MovieRecognitionScreenProps) {
  return (
    <div className="flex flex-col min-h-full">
      {!isOnline && <OfflineBanner />}

      {phase === 'analyzing' && (
        <div className="flex-1 flex flex-col items-center justify-center p-6">
          <LoadingStateView message="Analyzing dialogue & visual scene clues against TMDB…" />
          <button
            type="button"
            onClick={onCancel}
            className="min-h-[44px] px-5 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-sm font-medium text-[#0A1222] dark:text-white cursor-pointer"
          >
            Cancel Analysis
          </button>
        </div>
      )}

      {phase === 'error' && (
        <div className="flex-1 flex flex-col items-center justify-center p-5 gap-3">
          <ErrorStateView
            message="Movie recognition request timed out or no backend credentials were detected."
            onRetry={onCancel}
          />
          <button
            type="button"
            onClick={onCancel}
            className="min-h-[44px] px-5 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-sm font-medium text-[#0A1222] dark:text-white cursor-pointer"
          >
            Back to Options
          </button>
        </div>
      )}

      {phase === 'recording-audio' && (
        <div className="flex-1 flex flex-col items-center justify-center p-4 min-[360px]:p-6 text-center bg-[radial-gradient(circle_at_top,rgba(37,139,255,0.10),transparent_50%)]">
          <RecognitionOrbButton
            icon={<Mic className="w-10 h-10 min-[380px]:w-12 min-[380px]:h-12" />}
            label="Recording movie audio"
            isActive={true}
            onClick={() => {}}
            sizeClass="w-28 h-28 min-[380px]:w-36 min-[380px]:h-36"
          />
          <div className="mt-2">
            <WaveformVisualizer isListening={true} />
          </div>
          <p className="mt-4 text-base font-semibold text-[#258BFF] dark:text-[#40D9FF] tabular-nums">
            Listening to dialogue… {elapsedSeconds}s / 8s
          </p>
          <p className="text-xs text-slate-600 dark:text-[#9AA8C7] mt-1">
            Capturing film dialogue & score cues (sample preview)
          </p>
          <button
            type="button"
            onClick={onCancel}
            className="mt-6 min-h-[44px] px-5 py-2.5 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] bg-white dark:bg-[#101829] text-sm font-medium text-[#0A1222] dark:text-white inline-flex items-center gap-2 cursor-pointer"
          >
            <X className="w-4 h-4" />
            <span>Cancel Recognition</span>
          </button>
        </div>
      )}

      {phase === 'camera' && (
        <div className="p-4 min-[360px]:p-5 @md:p-7 flex flex-col gap-3">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-1.5 min-w-0">
              <button
                type="button"
                onClick={onCloseCamera}
                aria-label="Back to options"
                className="w-11 h-11 rounded-xl flex items-center justify-center hover:bg-slate-200/60 dark:hover:bg-[#162238] text-[#0A1222] dark:text-white cursor-pointer shrink-0"
              >
                <ArrowLeft className="w-5 h-5" />
              </button>
              <h2 className="text-base min-[360px]:text-lg font-bold text-[#0A1222] dark:text-white truncate">
                Visual Scene Capture
              </h2>
            </div>
            <span className="text-xs font-mono font-semibold text-[#258BFF] dark:text-[#40D9FF] tabular-nums shrink-0">
              {capturedFrames.length}/4 frames
            </span>
          </div>

          {!cameraGranted ? (
            <PermissionRationaleCard
              title="Camera Access Needed"
              explanation="SoundScene uses your camera to capture frames of a movie or TV scene on screen for AI-assisted visual identification."
              onGrant={onGrantCamera}
            />
          ) : (
            <div className="relative w-full h-56 min-[380px]:h-64 @md:h-80 rounded-2xl overflow-hidden border border-[#258BFF]/40 bg-[#080D18]">
              <img
                src={SAMPLE_CAMERA_SCENE_URL}
                alt="Simulated camera viewfinder pointing at sci-fi television scene"
                referrerPolicy="no-referrer"
                className="w-full h-full object-cover"
              />
              {/* Subtle framing corner guides */}
              <div className="absolute inset-4 pointer-events-none border border-white/25 rounded-xl" />
              <div className="absolute top-3 left-3 text-[11px] font-medium text-white/90 bg-black/55 px-2.5 py-1 rounded-md backdrop-blur-xs">
                Camera Preview · Sample Frame
              </div>

              {/* Bottom Camera Controls */}
              <div className="absolute bottom-0 inset-x-0 bg-gradient-to-t from-black/80 via-black/40 to-transparent py-3 px-5 flex items-center justify-evenly">
                <button
                  type="button"
                  onClick={onCaptureSampleFrame}
                  disabled={capturedFrames.length >= 4}
                  aria-label="Pick sample scene image"
                  className="w-11 h-11 rounded-full bg-[#101829]/85 border border-white/20 text-white flex items-center justify-center disabled:opacity-40 cursor-pointer"
                >
                  <ImagePlus className="w-5 h-5" />
                </button>

                <button
                  type="button"
                  onClick={onCaptureSampleFrame}
                  disabled={capturedFrames.length >= 4}
                  aria-label="Capture Frame"
                  className="w-16 h-16 rounded-full bg-[#258BFF] border-3 border-white text-white flex items-center justify-center shadow-lg active:scale-95 transition-transform disabled:opacity-40 cursor-pointer"
                >
                  <Camera className="w-7 h-7" />
                </button>

                <button
                  type="button"
                  onClick={onClearFrames}
                  disabled={capturedFrames.length === 0}
                  aria-label="Clear captured frames"
                  className="w-11 h-11 rounded-full bg-[#101829]/85 border border-white/20 text-[#40D9FF] flex items-center justify-center disabled:opacity-40 cursor-pointer"
                >
                  <RefreshCw className="w-5 h-5" />
                </button>
              </div>
            </div>
          )}

          {capturedFrames.length > 0 ? (
            <div className="space-y-3 mt-1">
              <div className="flex items-center justify-between">
                <span className="text-sm font-semibold text-[#0A1222] dark:text-white">
                  Captured Frames
                </span>
                <button
                  type="button"
                  onClick={onClearFrames}
                  className="text-xs font-semibold text-[#FF5A67] cursor-pointer"
                >
                  Clear All
                </button>
              </div>
              <div className="flex gap-2.5 overflow-x-auto pb-1">
                {capturedFrames.map((src, idx) => (
                  <div
                    key={`${src}-${idx}`}
                    className="relative w-20 h-20 rounded-xl overflow-hidden border border-[#40D9FF]/40 shrink-0"
                  >
                    <img
                      src={src}
                      alt={`Captured frame ${idx + 1}`}
                      referrerPolicy="no-referrer"
                      className="w-full h-full object-cover"
                    />
                    <button
                      type="button"
                      onClick={() => onRemoveFrame(idx)}
                      aria-label={`Remove frame ${idx + 1}`}
                      className="absolute top-1 right-1 w-6 h-6 rounded-full bg-black/75 text-white flex items-center justify-center cursor-pointer"
                    >
                      <X className="w-3.5 h-3.5" />
                    </button>
                  </div>
                ))}
              </div>
              <button
                type="button"
                onClick={onAnalyzeFrames}
                className="w-full min-h-[48px] rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white font-semibold text-sm inline-flex items-center justify-center gap-2 cursor-pointer"
              >
                <Check className="w-4 h-4" />
                <span>Identify Scene</span>
              </button>
            </div>
          ) : (
            <p className="text-xs text-center text-slate-600 dark:text-[#9AA8C7] mt-1 leading-relaxed">
              Tap the shutter button to capture 1–4 frames from your screen, then tap Identify
              Scene.
            </p>
          )}
        </div>
      )}

      {phase === 'hub' && (
        <div className="p-4 min-[360px]:p-5 @md:p-7 space-y-4">
          <div>
            <h1 className="text-2xl font-bold text-[#0A1222] dark:text-white">
              Identify Movie or Series
            </h1>
            <p className="text-sm text-slate-600 dark:text-[#9AA8C7] mt-1">
              Choose how you&apos;d like to discover what&apos;s playing on screen.
            </p>
          </div>

          {!micGranted && (
            <PermissionRationaleCard
              title="Microphone Permission Disabled"
              explanation="Enable microphone access to test Audio Recognition, or use Visual Recognition below."
              onGrant={onGrantMic}
            />
          )}

          <div className="space-y-4 @md:grid @md:grid-cols-2 @md:gap-4 @md:space-y-0">
            {/* Audio Recognition Option */}
            <div className="rounded-2xl bg-white dark:bg-[#101829] border border-[#258BFF]/30 p-5 flex flex-col justify-between gap-4">
              <div className="space-y-4">
                <div className="flex items-center gap-3.5">
                  <div className="w-12 h-12 rounded-xl bg-[#258BFF]/15 text-[#258BFF] flex items-center justify-center shrink-0">
                    <Mic className="w-6 h-6" />
                  </div>
                  <div className="min-w-0">
                    <h2 className="text-base font-bold text-[#0A1222] dark:text-white">
                      Audio Recognition
                    </h2>
                    <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">
                      Dialogue & soundtrack cues
                    </p>
                  </div>
                </div>
                <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
                  Listen to spoken dialogue, score cues, or trailer audio to find candidate films and
                  TV shows.
                </p>
              </div>
              <button
                type="button"
                onClick={micGranted ? onStartAudioRecognition : onGrantMic}
                className="w-full min-h-[48px] rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-sm font-semibold inline-flex items-center justify-center gap-2 transition-colors cursor-pointer"
              >
                <Mic className="w-4 h-4 shrink-0" />
                <span>{micGranted ? 'Start Listening' : 'Allow Mic & Listen'}</span>
              </button>
            </div>

            {/* Visual Recognition Option */}
            <div className="rounded-2xl bg-white dark:bg-[#101829] border border-[#40D9FF]/30 p-5 flex flex-col justify-between gap-4">
              <div className="space-y-4">
                <div className="flex items-center gap-3.5">
                  <div className="w-12 h-12 rounded-xl bg-[#40D9FF]/15 text-[#258BFF] dark:text-[#40D9FF] flex items-center justify-center shrink-0">
                    <Camera className="w-6 h-6" />
                  </div>
                  <div className="min-w-0">
                    <h2 className="text-base font-bold text-[#0A1222] dark:text-white">
                      Visual Recognition
                    </h2>
                    <p className="text-xs text-slate-600 dark:text-[#9AA8C7]">
                      CameraX frame capture
                    </p>
                  </div>
                </div>
                <p className="text-xs text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
                  Point your camera at a screen or capture up to 4 scene frames for AI-assisted visual
                  identification.
                </p>
              </div>
              <div className="space-y-2.5">
                <button
                  type="button"
                  onClick={onOpenCamera}
                  className="w-full min-h-[48px] rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-sm font-semibold inline-flex items-center justify-center gap-2 transition-colors cursor-pointer"
                >
                  <Camera className="w-4 h-4 shrink-0" />
                  <span>Open Camera</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onOpenCamera();
                    if (capturedFrames.length === 0) onCaptureSampleFrame();
                  }}
                  className="w-full min-h-[44px] rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-[#0A1222] dark:text-white text-xs font-semibold inline-flex items-center justify-center gap-2 hover:border-[#258BFF] transition-colors cursor-pointer"
                >
                  <ImagePlus className="w-4 h-4 shrink-0" />
                  <span>Load Sample Scene Frame</span>
                </button>
              </div>
            </div>
          </div>

          <SampleNoticeInline />
        </div>
      )}
    </div>
  );
}
