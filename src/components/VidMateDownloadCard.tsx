import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  CloudOff,
  Download,
  ExternalLink,
  Info,
  RefreshCw,
} from 'lucide-react';
import {
  DownloadAvailabilityState,
  DownloadMediaQuery,
  downloadPlatformRegistry,
  VidMatePreviewScenario,
} from '../downloads/downloadIntegration';

interface VidMateDownloadCardProps {
  query: DownloadMediaQuery;
  isOnline: boolean;
  scenario: VidMatePreviewScenario;
  onLaunchVidMate: (query: DownloadMediaQuery) => void;
  onInstallVidMate: (url: string) => void;
  onScenarioChange: (next: VidMatePreviewScenario) => void;
  onReturnToResults?: () => void;
}

export function VidMateDownloadCard({
  query,
  isOnline,
  scenario,
  onLaunchVidMate,
  onInstallVidMate,
  onScenarioChange,
  onReturnToResults,
}: VidMateDownloadCardProps) {
  const [state, setState] = useState<DownloadAvailabilityState>({
    status: 'checking',
    platformName: 'VidMate',
  });
  const [waitingInstallReturn, setWaitingInstallReturn] = useState(false);

  const runCheck = () => {
    const provider = downloadPlatformRegistry.getProvider('vidmate');
    if (!provider) {
      setState({
        status: 'error',
        platformName: 'VidMate',
        message: 'VidMate provider is not registered.',
      });
      return;
    }
    setState({ status: 'checking', platformName: provider.displayName });
    const timer = window.setTimeout(() => {
      setState(provider.checkAvailability(query, { isOnline, scenario }));
    }, 320);
    return () => window.clearTimeout(timer);
  };

  useEffect(() => {
    return runCheck();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [query.title, query.externalId, isOnline, scenario]);

  return (
    <div className="w-full rounded-2xl bg-white dark:bg-[#101829] border border-[#258BFF]/30 p-4 text-left space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2 min-w-0">
          <Download className="w-4 h-4 text-[#258BFF] shrink-0" />
          <h3 className="text-sm font-bold text-[#0A1222] dark:text-white">
            Download with VidMate
          </h3>
        </div>
        <span className="text-[11px] text-slate-500 dark:text-[#9AA8C7] whitespace-nowrap">
          VidMate Integration
        </span>
      </div>

      {state.status === 'checking' && (
        <div className="flex items-center gap-2.5 text-xs text-slate-600 dark:text-[#9AA8C7] py-1">
          <span className="w-4 h-4 rounded-full border-2 border-[#258BFF]/30 border-t-[#258BFF] animate-spin shrink-0" />
          <span>Checking VidMate installation & availability…</span>
        </div>
      )}

      {state.status === 'verified-available' && (
        <div className="space-y-3">
          <div className="flex items-start gap-2">
            <CheckCircle2 className="w-4 h-4 text-[#2ED573] shrink-0 mt-0.5" />
            <div className="space-y-0.5">
              <p className="text-xs font-semibold text-[#2ED573]">{state.statusMessage}</p>
              <p className="text-[11px] text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
                {state.authorizedNote}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => onLaunchVidMate(query)}
            className="w-full min-h-[46px] rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-xs font-semibold inline-flex items-center justify-center gap-2 transition-colors cursor-pointer"
          >
            <Download className="w-4 h-4" />
            <span>Download with VidMate</span>
          </button>
        </div>
      )}

      {state.status === 'verification-unsupported' && (
        <div className="space-y-3">
          <div className="flex items-start gap-2">
            <Info className="w-4 h-4 text-[#258BFF] dark:text-[#40D9FF] shrink-0 mt-0.5" />
            <div className="space-y-1">
              <p className="text-xs font-semibold text-[#258BFF] dark:text-[#40D9FF]">
                VidMate installed · Automatic availability check unsupported
              </p>
              <p className="text-[11px] text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
                {state.explanation}
              </p>
              <p className="text-[11px] text-slate-500 dark:text-[#9AA8C7]">
                Only download media authorized by the content owner or official distributor.
              </p>
            </div>
          </div>
          {state.canLaunchApp && (
            <button
              type="button"
              onClick={() => onLaunchVidMate(query)}
              className="w-full min-h-[46px] rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-xs font-semibold inline-flex items-center justify-center gap-2 transition-colors cursor-pointer"
            >
              <Download className="w-4 h-4" />
              <span>Download with VidMate</span>
            </button>
          )}
        </div>
      )}

      {state.status === 'unavailable' && (
        <div className="space-y-3">
          <div className="rounded-xl bg-[#FFB020]/12 border border-[#FFB020]/30 p-3 flex items-center gap-2.5">
            <AlertTriangle className="w-4 h-4 text-[#FFB020] shrink-0" />
            <p className="text-xs font-semibold text-[#FFB020]">{state.message}</p>
          </div>
          {onReturnToResults && (
            <button
              type="button"
              onClick={onReturnToResults}
              className="w-full min-h-[44px] rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white cursor-pointer"
            >
              Return to Results
            </button>
          )}
        </div>
      )}

      {state.status === 'not-installed' && (
        <div className="space-y-3">
          <div className="space-y-1">
            <p className="text-xs font-semibold text-[#0A1222] dark:text-white">{state.message}</p>
            <p className="text-[11px] text-slate-600 dark:text-[#9AA8C7] leading-relaxed">
              {waitingInstallReturn
                ? 'After installing VidMate from its official site, tap Continue to re-check device installation.'
                : 'Open the verified official VidMate website to install manually, then return to SoundScene.'}
            </p>
          </div>
          <div className="flex flex-wrap min-[340px]:flex-nowrap gap-2">
            <button
              type="button"
              onClick={() => {
                setWaitingInstallReturn(true);
                onInstallVidMate(state.officialInstallUrl);
              }}
              className="flex-1 min-w-[140px] min-h-[44px] px-3 rounded-xl bg-[#258BFF] hover:bg-[#1761CC] text-white text-xs font-semibold inline-flex items-center justify-center gap-1.5 whitespace-nowrap cursor-pointer"
            >
              <ExternalLink className="w-3.5 h-3.5 shrink-0" />
              <span>Install VidMate</span>
            </button>
            <button
              type="button"
              onClick={() => {
                setWaitingInstallReturn(false);
                onScenarioChange('unsupported-api');
              }}
              className="min-h-[44px] px-3 rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-1.5 whitespace-nowrap cursor-pointer"
            >
              <RefreshCw className="w-3.5 h-3.5 shrink-0" />
              <span>{waitingInstallReturn ? 'Continue' : 'Re-check'}</span>
            </button>
          </div>
        </div>
      )}

      {state.status === 'offline' && (
        <div className="space-y-3">
          <div className="flex items-start gap-2 text-xs text-slate-600 dark:text-[#9AA8C7]">
            <CloudOff className="w-4 h-4 text-[#FFB020] shrink-0 mt-0.5" />
            <span>{state.message}</span>
          </div>
          <button
            type="button"
            onClick={runCheck}
            className="w-full min-h-[44px] rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-1.5 cursor-pointer"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            <span>Retry Check</span>
          </button>
        </div>
      )}

      {state.status === 'error' && (
        <div className="space-y-3">
          <p className="text-xs text-[#FF5A67]">{state.message}</p>
          <button
            type="button"
            onClick={() => {
              onScenarioChange('unsupported-api');
              runCheck();
            }}
            className="w-full min-h-[44px] rounded-xl border border-[#CFDBEE] dark:border-[#23324F] text-xs font-semibold text-[#0A1222] dark:text-white inline-flex items-center justify-center gap-1.5 cursor-pointer"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            <span>Retry</span>
          </button>
        </div>
      )}
    </div>
  );
}
