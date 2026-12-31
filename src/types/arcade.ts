export type GameCategory =
  | 'Acción'
  | 'Aventura'
  | 'Carreras'
  | 'Deportes'
  | 'Estrategia'
  | 'RPG'
  | 'Indie'
  | 'Utilidad';

export type NavSection = 'library' | 'stats' | 'updater' | 'android';

export type ViewMode = 'grid' | 'carousel';

export type ThemeMode = 'dark' | 'light';

export interface InstalledApp {
  id: string;
  packageName: string;
  label: string;
  developer: string;
  versionName: string;
  sizeMb: number;
  category: GameCategory;
  isDetectedGame: boolean;
  coverUrl?: string;
  accentHue: 'cobalt' | 'amber' | 'emerald' | 'slate' | 'rose' | 'teal';
  summary: string;
  isFavorite: boolean;
  isInLibrary: boolean;
  isHidden: boolean;
  launchCount: number;
  totalMinutesPlayed: number;
  lastLaunchedIso: string | null;
}

export interface UpdaterConfig {
  appVersionName: string;
  appVersionCode: number;
  releaseUrl: string;
  updateToken: string;
}

export interface SimulatedReleaseResponse {
  tag_name: string;
  name: string;
  body: string;
  published_at: string;
  assets: Array<{
    name: string;
    size: number;
    browser_download_url: string;
  }>;
}
