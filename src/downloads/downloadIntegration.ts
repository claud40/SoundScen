import { MediaCategory } from '../types/soundscene';

export interface DownloadMediaQuery {
  title: string;
  subtitle: string;
  category: MediaCategory;
  releaseYear?: string;
  externalId?: string;
}

export type VidMatePreviewScenario =
  | 'unsupported-api'
  | 'available-demo'
  | 'unavailable'
  | 'not-installed'
  | 'error';

export type DownloadAvailabilityState =
  | { status: 'checking'; platformName: string }
  | {
      status: 'verified-available';
      platformName: string;
      statusMessage: string;
      authorizedNote: string;
      isPreviewSimulation: boolean;
    }
  | {
      status: 'verification-unsupported';
      platformName: string;
      explanation: string;
      canLaunchApp: boolean;
    }
  | {
      status: 'unavailable';
      platformName: string;
      message: string;
    }
  | {
      status: 'not-installed';
      platformName: string;
      message: string;
      officialInstallUrl: string;
    }
  | {
      status: 'offline';
      platformName: string;
      message: string;
    }
  | {
      status: 'error';
      platformName: string;
      message: string;
    };

export interface DownloadPlatformProvider {
  readonly platformId: string;
  readonly displayName: string;
  readonly officialInstallUrl: string;
  checkAvailability(
    query: DownloadMediaQuery,
    options: { isOnline: boolean; scenario: VidMatePreviewScenario }
  ): DownloadAvailabilityState;
}

export const VIDMATE_OFFICIAL_INSTALL_URL = 'https://www.vidmateapp.com/';

export class VidMatePreviewProvider implements DownloadPlatformProvider {
  readonly platformId = 'vidmate';
  readonly displayName = 'VidMate';
  readonly officialInstallUrl = VIDMATE_OFFICIAL_INSTALL_URL;

  checkAvailability(
    query: DownloadMediaQuery,
    options: { isOnline: boolean; scenario: VidMatePreviewScenario }
  ): DownloadAvailabilityState {
    if (!options.isOnline) {
      return {
        status: 'offline',
        platformName: this.displayName,
        message: 'No internet connection. Connect to the internet to check VidMate availability.',
      };
    }

    if (!query.title.trim()) {
      return {
        status: 'unavailable',
        platformName: this.displayName,
        message: 'Not Found on VidMate.',
      };
    }

    switch (options.scenario) {
      case 'not-installed':
        return {
          status: 'not-installed',
          platformName: this.displayName,
          message: 'VidMate is not installed on your device.',
          officialInstallUrl: this.officialInstallUrl,
        };
      case 'unavailable':
        return {
          status: 'unavailable',
          platformName: this.displayName,
          message: 'Not Found on VidMate.',
        };
      case 'available-demo':
        return {
          status: 'verified-available',
          platformName: this.displayName,
          statusMessage: `Available for ${query.title} (Preview Simulation)`,
          authorizedNote:
            'Simulated availability preview. On device, only download content authorized by rights holders.',
          isPreviewSimulation: true,
        };
      case 'error':
        return {
          status: 'error',
          platformName: this.displayName,
          message: 'Unable to open VidMate or complete availability check.',
        };
      case 'unsupported-api':
      default:
        return {
          status: 'verification-unsupported',
          platformName: this.displayName,
          explanation:
            'Automatic availability checking is not technically supported by VidMate because VidMate has no public API or verified search deep link. Installed devices can open VidMate directly to search authorized releases.',
          canLaunchApp: true,
        };
    }
  }
}

export class DownloadPlatformRegistry {
  private providers: DownloadPlatformProvider[];

  constructor(initialProviders: DownloadPlatformProvider[] = [new VidMatePreviewProvider()]) {
    this.providers = initialProviders;
  }

  getSupportedPlatforms(): DownloadPlatformProvider[] {
    return [...this.providers];
  }

  getProvider(platformId: string): DownloadPlatformProvider | undefined {
    return this.providers.find((p) => p.platformId === platformId);
  }
}

export const downloadPlatformRegistry = new DownloadPlatformRegistry();
