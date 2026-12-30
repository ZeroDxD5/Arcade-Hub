/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import { useEffect, useMemo, useRef, useState } from 'react';
import {
  BarChart3,
  ChevronLeft,
  ChevronRight,
  Code2,
  EyeOff,
  GalleryHorizontal,
  Gamepad2,
  LayoutGrid,
  Moon,
  Play,
  RefreshCw,
  Search,
  SlidersHorizontal,
  Star,
  Sun,
} from 'lucide-react';
import { AndroidCodeView } from './components/AndroidCodeView';
import { ExportModal } from './components/ExportModal';
import { GameCover } from './components/GameCover';
import { GameDetailModal } from './components/GameDetailModal';
import { StatsView } from './components/StatsView';
import { UpdaterView } from './components/UpdaterView';
import { INITIAL_INSTALLED_APPS } from './data/catalog';
import {
  GameCategory,
  InstalledApp,
  NavSection,
  ThemeMode,
  UpdaterConfig,
  ViewMode,
} from './types/arcade';

const STORAGE_KEYS = {
  apps: 'arcade_hub_apps_v1',
  theme: 'arcade_hub_theme_v1',
  viewMode: 'arcade_hub_view_mode_v1',
  hideNonGames: 'arcade_hub_hide_non_games_v1',
  updater: 'arcade_hub_updater_v1',
};

const DEFAULT_UPDATER_CONFIG: UpdaterConfig = {
  appVersionName: '1.0.0',
  appVersionCode: 1,
  releaseUrl: 'https://api.github.com/repos/TU_USUARIO/TU_REPO/releases/latest',
  updateToken: '',
};

function readStored<T>(key: string, fallback: T): T {
  try {
    const raw = window.localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : fallback;
  } catch {
    return fallback;
  }
}

export default function App() {
  const [section, setSection] = useState<NavSection>('library');
  const [apps, setApps] = useState<InstalledApp[]>(() =>
    readStored<InstalledApp[]>(STORAGE_KEYS.apps, INITIAL_INSTALLED_APPS)
  );
  const [theme, setTheme] = useState<ThemeMode>(() =>
    readStored<ThemeMode>(STORAGE_KEYS.theme, 'dark')
  );
  const [viewMode, setViewMode] = useState<ViewMode>(() =>
    readStored<ViewMode>(STORAGE_KEYS.viewMode, 'grid')
  );
  const [hideNonGames, setHideNonGames] = useState<boolean>(() =>
    readStored<boolean>(STORAGE_KEYS.hideNonGames, true)
  );
  const [updaterConfig, setUpdaterConfig] = useState<UpdaterConfig>(() =>
    readStored<UpdaterConfig>(STORAGE_KEYS.updater, DEFAULT_UPDATER_CONFIG)
  );

  const [searchQuery, setSearchQuery] = useState('');
  const [favoritesOnly, setFavoritesOnly] = useState(false);
  const [selectedCategory, setSelectedCategory] = useState<string>('Todas');
  const [exportOpen, setExportOpen] = useState(false);
  const [detailAppId, setDetailAppId] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const carouselRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const root = document.documentElement;
    if (theme === 'dark') {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    try {
      window.localStorage.setItem(STORAGE_KEYS.theme, JSON.stringify(theme));
    } catch {
      // Ignorar errores de cuota local
    }
  }, [theme]);

  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEYS.apps, JSON.stringify(apps));
    } catch {
      // Ignorar errores de cuota local
    }
  }, [apps]);

  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEYS.viewMode, JSON.stringify(viewMode));
    } catch {
      // Ignorar errores de cuota local
    }
  }, [viewMode]);

  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEYS.hideNonGames, JSON.stringify(hideNonGames));
    } catch {
      // Ignorar errores de cuota local
    }
  }, [hideNonGames]);

  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEYS.updater, JSON.stringify(updaterConfig));
    } catch {
      // Ignorar errores de cuota local
    }
  }, [updaterConfig]);

  const notify = (message: string) => {
    setToast(message);
    window.setTimeout(() => {
      setToast((current) => (current === message ? null : current));
    }, 3200);
  };

  const availableCategories = useMemo(() => {
    const pool = hideNonGames ? apps.filter((a) => a.isDetectedGame) : apps;
    const unique = Array.from(new Set(pool.map((a) => a.category))).sort();
    return ['Todas', ...unique];
  }, [apps, hideNonGames]);

  const filteredApps = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return apps
      .filter((app) => {
        if (hideNonGames && !app.isDetectedGame) return false;
        if (app.isHidden && hideNonGames) return false;
        if (favoritesOnly && !app.isFavorite) return false;
        if (selectedCategory !== 'Todas' && app.category !== selectedCategory) return false;
        if (
          q &&
          !app.label.toLowerCase().includes(q) &&
          !app.packageName.toLowerCase().includes(q) &&
          !app.category.toLowerCase().includes(q)
        ) {
          return false;
        }
        return true;
      })
      .sort((a, b) => {
        if (a.isFavorite !== b.isFavorite) return a.isFavorite ? -1 : 1;
        if (b.launchCount !== a.launchCount) return b.launchCount - a.launchCount;
        return a.label.localeCompare(b.label, 'es');
      });
  }, [apps, hideNonGames, favoritesOnly, selectedCategory, searchQuery]);

  const featuredApp = useMemo(() => {
    const games = apps.filter((a) => a.isDetectedGame && !a.isHidden);
    return (
      [...games].sort((a, b) => {
        if (a.isFavorite !== b.isFavorite) return a.isFavorite ? -1 : 1;
        return (b.lastLaunchedIso ?? '').localeCompare(a.lastLaunchedIso ?? '');
      })[0] ?? null
    );
  }, [apps]);

  const detailApp = useMemo(
    () => apps.find((a) => a.id === detailAppId) ?? null,
    [apps, detailAppId]
  );

  const nonGameCount = apps.filter((a) => !a.isDetectedGame).length;
  const totalGames = apps.filter((a) => a.isDetectedGame).length;
  const favoriteCount = apps.filter((a) => a.isFavorite && a.isDetectedGame).length;

  const handleLaunch = (app: InstalledApp) => {
    const nowIso = new Date().toISOString();
    setApps((prev) =>
      prev.map((item) =>
        item.id === app.id
          ? {
              ...item,
              launchCount: item.launchCount + 1,
              totalMinutesPlayed: item.totalMinutesPlayed + 15,
              lastLaunchedIso: nowIso,
            }
          : item
      )
    );
    notify(`Iniciando ${app.label} (${app.packageName})`);
  };

  const handleToggleFavorite = (id: string) => {
    setApps((prev) =>
      prev.map((item) => (item.id === id ? { ...item, isFavorite: !item.isFavorite } : item))
    );
  };

  const handleToggleHidden = (id: string) => {
    setApps((prev) =>
      prev.map((item) => (item.id === id ? { ...item, isHidden: !item.isHidden } : item))
    );
    notify('Visibilidad actualizada en almacenamiento local.');
  };

  const handleChangeCategory = (id: string, category: GameCategory) => {
    setApps((prev) => prev.map((item) => (item.id === id ? { ...item, category } : item)));
    notify(`Categoría actualizada a ${category}.`);
  };

  const scrollCarousel = (direction: 'prev' | 'next') => {
    const container = carouselRef.current;
    if (!container) return;
    const offset = direction === 'next' ? 380 : -380;
    container.scrollBy({ left: offset, behavior: 'smooth' });
  };

  const navItems: Array<{ id: NavSection; label: string; icon: typeof Gamepad2 }> = [
    { id: 'library', label: 'Biblioteca', icon: Gamepad2 },
    { id: 'stats', label: 'Estadísticas', icon: BarChart3 },
    { id: 'updater', label: 'Actualizaciones', icon: RefreshCw },
    { id: 'android', label: 'Android', icon: Code2 },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-[#F4F6F9] dark:bg-[#0B0D11] text-[#0F141E] dark:text-[#F2F4F8] transition-colors duration-200">
      {/* Top Bar Contract: 3 zonas exactas separadas por gap-8 */}
      <header className="sticky top-0 z-30 border-b border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9]/90 dark:bg-[#0B0D11]/90 backdrop-blur-md">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-8">
          <button
            type="button"
            onClick={() => setSection('library')}
            className="font-display text-xl font-bold tracking-tight text-[#0F141E] dark:text-[#F2F4F8] whitespace-nowrap shrink-0"
          >
            Arcade Hub
          </button>

          <nav
            aria-label="Navegación principal"
            className="hidden md:flex items-center gap-7 text-sm font-medium"
          >
            {navItems.map((item) => {
              const active = section === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setSection(item.id)}
                  className={`relative py-1 whitespace-nowrap shrink-0 transition-colors ${
                    active
                      ? 'text-[#0F141E] dark:text-[#F2F4F8] font-semibold'
                      : 'text-[#5A6475] dark:text-[#929BAC] hover:text-[#0F141E] dark:hover:text-[#F2F4F8]'
                  }`}
                >
                  {item.label}
                  {active && (
                    <span
                      aria-hidden="true"
                      className="absolute left-0 right-0 -bottom-[21px] h-[2px] bg-[#2563EB] dark:bg-[#3B82F6]"
                    />
                  )}
                </button>
              );
            })}
          </nav>

          <button
            type="button"
            onClick={() => setExportOpen(true)}
            className="min-h-[40px] px-4 py-2 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-sm font-medium hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] transition-colors whitespace-nowrap shrink-0"
          >
            Exportar PDF
          </button>
        </div>
      </header>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 pt-6 pb-24 md:pb-14">
        {section === 'library' && (
          <div className="space-y-8">
            {/* Hero Spotlight: último favorito jugado */}
            {featuredApp && (
              <section className="rounded-3xl overflow-hidden border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] grid grid-cols-1 lg:grid-cols-12 items-stretch">
                <div className="lg:col-span-5 p-6 sm:p-8 flex flex-col justify-between gap-6">
                  <div>
                    <p className="text-xs text-[#5A6475] dark:text-[#929BAC]">
                      {featuredApp.category} · v{updaterConfig.appVersionName} · {totalGames} juegos instalados
                    </p>
                    <h1 className="font-display text-3xl sm:text-4xl font-bold tracking-tight mt-2 text-balance">
                      {featuredApp.label}
                    </h1>
                    <p className="text-sm text-[#424C5E] dark:text-[#B6BECC] leading-relaxed mt-3 max-w-md">
                      {featuredApp.summary}
                    </p>
                  </div>

                  <div className="space-y-4">
                    <div className="flex flex-wrap items-center gap-3 text-xs text-[#5A6475] dark:text-[#929BAC] tabular-nums">
                      <span>{featuredApp.launchCount} inicios</span>
                      <span aria-hidden="true">·</span>
                      <span>{(featuredApp.totalMinutesPlayed / 60).toFixed(1)} h jugadas</span>
                      <span aria-hidden="true">·</span>
                      <span>{favoriteCount} favoritos</span>
                    </div>

                    <div className="flex flex-wrap items-center gap-3">
                      <button
                        type="button"
                        onClick={() => handleLaunch(featuredApp)}
                        className="inline-flex items-center gap-2 min-h-[44px] px-5 py-2.5 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-sm font-semibold hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] transition-colors whitespace-nowrap shrink-0"
                      >
                        <Play className="h-4 w-4 fill-current" />
                        Jugar ahora
                      </button>
                      <button
                        type="button"
                        onClick={() => setDetailAppId(featuredApp.id)}
                        className="inline-flex items-center gap-2 min-h-[44px] px-4 py-2.5 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] text-sm font-medium hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors whitespace-nowrap shrink-0"
                      >
                        <SlidersHorizontal className="h-4 w-4" />
                        Detalles
                      </button>
                    </div>
                  </div>
                </div>

                <div className="lg:col-span-7 min-h-[240px] lg:min-h-[320px]">
                  <GameCover app={featuredApp} className="h-full w-full lg:h-full" />
                </div>
              </section>
            )}

            {/* Workspace Toolbar */}
            <section className="space-y-4">
              <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
                <div className="relative flex-1 max-w-md">
                  <Search
                    aria-hidden="true"
                    className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-[#5A6475] dark:text-[#929BAC]"
                  />
                  <input
                    type="search"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Buscar juegos o paquetes..."
                    aria-label="Buscar juegos o paquetes"
                    className="w-full h-11 pl-10 pr-4 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-sm placeholder:text-[#5A6475] dark:placeholder:text-[#7E8799] focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
                  />
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    onClick={() => setFavoritesOnly((prev) => !prev)}
                    className={`inline-flex items-center gap-1.5 min-h-[40px] px-3.5 py-2 rounded-xl border text-xs font-medium whitespace-nowrap shrink-0 transition-colors ${
                      favoritesOnly
                        ? 'border-[#D97706]/40 bg-[#D97706]/10 text-[#B45309] dark:text-[#FBBF24]'
                        : 'border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-[#424C5E] dark:text-[#B6BECC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B]'
                    }`}
                  >
                    <Star className={`h-3.5 w-3.5 ${favoritesOnly ? 'fill-current' : ''}`} />
                    Favoritos
                  </button>

                  <button
                    type="button"
                    onClick={() => setHideNonGames((prev) => !prev)}
                    className={`inline-flex items-center gap-1.5 min-h-[40px] px-3.5 py-2 rounded-xl border text-xs font-medium whitespace-nowrap shrink-0 transition-colors ${
                      hideNonGames
                        ? 'border-[#2563EB]/40 bg-[#2563EB]/10 dark:bg-[#3B82F6]/15 text-[#2563EB] dark:text-[#93C5FD]'
                        : 'border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-[#424C5E] dark:text-[#B6BECC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B]'
                    }`}
                  >
                    <EyeOff className="h-3.5 w-3.5" />
                    {hideNonGames ? `No-juegos ocultos (${nonGameCount})` : 'Mostrando todo'}
                  </button>

                  <div
                    role="group"
                    aria-label="Modo de vista"
                    className="inline-flex items-center p-1 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820]"
                  >
                    <button
                      type="button"
                      onClick={() => setViewMode('grid')}
                      aria-label="Vista en cuadrícula"
                      aria-pressed={viewMode === 'grid'}
                      className={`min-h-[32px] px-2.5 rounded-lg inline-flex items-center gap-1.5 text-xs font-medium transition-colors whitespace-nowrap ${
                        viewMode === 'grid'
                          ? 'bg-[#EBEEF4] dark:bg-[#1B202B] text-[#0F141E] dark:text-[#F2F4F8]'
                          : 'text-[#5A6475] dark:text-[#929BAC] hover:text-[#0F141E] dark:hover:text-[#F2F4F8]'
                      }`}
                    >
                      <LayoutGrid className="h-3.5 w-3.5" />
                      Cuadrícula
                    </button>
                    <button
                      type="button"
                      onClick={() => setViewMode('carousel')}
                      aria-label="Vista en carrusel"
                      aria-pressed={viewMode === 'carousel'}
                      className={`min-h-[32px] px-2.5 rounded-lg inline-flex items-center gap-1.5 text-xs font-medium transition-colors whitespace-nowrap ${
                        viewMode === 'carousel'
                          ? 'bg-[#EBEEF4] dark:bg-[#1B202B] text-[#0F141E] dark:text-[#F2F4F8]'
                          : 'text-[#5A6475] dark:text-[#929BAC] hover:text-[#0F141E] dark:hover:text-[#F2F4F8]'
                      }`}
                    >
                      <GalleryHorizontal className="h-3.5 w-3.5" />
                      Carrusel
                    </button>
                  </div>

                  <button
                    type="button"
                    onClick={() => setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'))}
                    aria-label={theme === 'dark' ? 'Cambiar a modo claro' : 'Cambiar a modo oscuro'}
                    className="inline-flex items-center justify-center min-h-[40px] min-w-[40px] rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-[#424C5E] dark:text-[#B6BECC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors"
                  >
                    {theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
                  </button>
                </div>
              </div>

              {/* Category Filter Bar */}
              <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
                {availableCategories.map((category) => {
                  const active = selectedCategory === category;
                  return (
                    <button
                      key={category}
                      type="button"
                      onClick={() => setSelectedCategory(category)}
                      className={`min-h-[36px] px-3.5 rounded-lg text-xs font-medium whitespace-nowrap shrink-0 transition-colors ${
                        active
                          ? 'bg-[#0F141E] dark:bg-[#F2F4F8] text-white dark:text-[#0F141E]'
                          : 'text-[#5A6475] dark:text-[#929BAC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] hover:text-[#0F141E] dark:hover:text-[#F2F4F8]'
                      }`}
                    >
                      {category}
                    </button>
                  );
                })}
              </div>
            </section>

            {/* Library Content */}
            {filteredApps.length === 0 ? (
              <div className="rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] p-12 text-center space-y-3">
                <h2 className="font-display text-xl font-bold">No hay títulos que coincidan</h2>
                <p className="text-sm text-[#5A6475] dark:text-[#929BAC]">
                  Probá limpiar la búsqueda, cambiar de categoría o mostrar las apps que no son juegos.
                </p>
                <button
                  type="button"
                  onClick={() => {
                    setSearchQuery('');
                    setFavoritesOnly(false);
                    setSelectedCategory('Todas');
                  }}
                  className="mt-2 min-h-[40px] px-4 py-2 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] text-sm font-medium hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors"
                >
                  Restablecer filtros
                </button>
              </div>
            ) : viewMode === 'carousel' ? (
              <section className="space-y-4">
                <div className="flex items-center justify-between">
                  <p className="text-xs text-[#5A6475] dark:text-[#929BAC] tabular-nums">
                    {filteredApps.length} títulos en carrusel
                  </p>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => scrollCarousel('prev')}
                      aria-label="Anterior"
                      className="h-9 w-9 flex items-center justify-center rounded-lg border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors"
                    >
                      <ChevronLeft className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => scrollCarousel('next')}
                      aria-label="Siguiente"
                      className="h-9 w-9 flex items-center justify-center rounded-lg border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors"
                    >
                      <ChevronRight className="h-4 w-4" />
                    </button>
                  </div>
                </div>

                <div
                  ref={carouselRef}
                  className="flex gap-5 overflow-x-auto no-scrollbar snap-x snap-mandatory pb-3"
                >
                  {filteredApps.map((app) => (
                    <article
                      key={app.id}
                      className="group snap-start shrink-0 w-[290px] sm:w-[340px] rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] overflow-hidden flex flex-col"
                    >
                      <button
                        type="button"
                        onClick={() => setDetailAppId(app.id)}
                        className="block w-full aspect-[4/3] overflow-hidden text-left"
                      >
                        <GameCover app={app} className="h-full w-full" />
                      </button>
                      <div className="p-4 flex flex-col flex-1 justify-between gap-4">
                        <div>
                          <div className="flex items-start justify-between gap-2">
                            <button
                              type="button"
                              onClick={() => setDetailAppId(app.id)}
                              className="font-display text-lg font-bold tracking-tight truncate text-left hover:text-[#2563EB] dark:hover:text-[#60A5FA] transition-colors"
                            >
                              {app.label}
                            </button>
                            <button
                              type="button"
                              onClick={() => handleToggleFavorite(app.id)}
                              aria-label={app.isFavorite ? 'Quitar de favoritos' : 'Agregar a favoritos'}
                              className="p-1.5 rounded-lg text-[#5A6475] dark:text-[#929BAC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] shrink-0"
                            >
                              <Star
                                className={`h-4 w-4 ${
                                  app.isFavorite ? 'fill-[#D97706] text-[#D97706]' : ''
                                }`}
                              />
                            </button>
                          </div>
                          <p className="text-xs text-[#5A6475] dark:text-[#929BAC] tabular-nums mt-1">
                            {app.category} · {app.launchCount} inicios ·{' '}
                            {(app.totalMinutesPlayed / 60).toFixed(1)} h
                          </p>
                        </div>

                        <button
                          type="button"
                          onClick={() => handleLaunch(app)}
                          className="w-full min-h-[42px] inline-flex items-center justify-center gap-2 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-sm font-medium hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] transition-colors"
                        >
                          <Play className="h-3.5 w-3.5 fill-current" />
                          Jugar
                        </button>
                      </div>
                    </article>
                  ))}
                </div>
              </section>
            ) : (
              <section className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
                {filteredApps.map((app) => (
                  <article
                    key={app.id}
                    className="group rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] overflow-hidden flex flex-col"
                  >
                    <button
                      type="button"
                      onClick={() => setDetailAppId(app.id)}
                      className="block w-full aspect-[4/3] overflow-hidden text-left"
                    >
                      <GameCover app={app} className="h-full w-full" />
                    </button>

                    <div className="p-4 flex flex-col flex-1 justify-between gap-3.5">
                      <div>
                        <div className="flex items-start justify-between gap-2">
                          <button
                            type="button"
                            onClick={() => setDetailAppId(app.id)}
                            className="font-display text-base font-bold tracking-tight truncate text-left hover:text-[#2563EB] dark:hover:text-[#60A5FA] transition-colors"
                          >
                            {app.label}
                          </button>
                          <button
                            type="button"
                            onClick={() => handleToggleFavorite(app.id)}
                            aria-label={app.isFavorite ? 'Quitar de favoritos' : 'Agregar a favoritos'}
                            className="p-1 rounded-lg text-[#5A6475] dark:text-[#929BAC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] shrink-0"
                          >
                            <Star
                              className={`h-4 w-4 ${
                                app.isFavorite ? 'fill-[#D97706] text-[#D97706]' : ''
                              }`}
                            />
                          </button>
                        </div>

                        <p className="text-xs text-[#5A6475] dark:text-[#929BAC] tabular-nums mt-1 truncate">
                          {app.category} · {app.launchCount} inicios ·{' '}
                          {(app.totalMinutesPlayed / 60).toFixed(1)} h
                        </p>
                      </div>

                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => handleLaunch(app)}
                          className="flex-1 min-h-[40px] inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-xs font-semibold hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] transition-colors whitespace-nowrap"
                        >
                          <Play className="h-3.5 w-3.5 fill-current" />
                          Jugar
                        </button>
                        <button
                          type="button"
                          onClick={() => setDetailAppId(app.id)}
                          aria-label={`Opciones de ${app.label}`}
                          className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] text-[#5A6475] dark:text-[#929BAC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors"
                        >
                          <SlidersHorizontal className="h-4 w-4" />
                        </button>
                      </div>
                    </div>
                  </article>
                ))}
              </section>
            )}
          </div>
        )}

        {section === 'stats' && (
          <StatsView
            apps={apps}
            onOpenExport={() => setExportOpen(true)}
            onSelectApp={(app) => setDetailAppId(app.id)}
          />
        )}

        {section === 'updater' && (
          <UpdaterView
            config={updaterConfig}
            onUpdateConfig={setUpdaterConfig}
            onNotify={notify}
          />
        )}

        {section === 'android' && <AndroidCodeView onNotify={notify} />}
      </main>

      {/* Mobile Bottom Tab Bar */}
      <nav
        aria-label="Navegación móvil"
        className="md:hidden fixed bottom-0 left-0 right-0 z-40 border-t border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9]/95 dark:bg-[#0B0D11]/95 backdrop-blur-md"
      >
        <div className="grid grid-cols-4 h-16">
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = section === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setSection(item.id)}
                className={`flex flex-col items-center justify-center gap-1 text-[10px] font-medium transition-colors ${
                  active
                    ? 'text-[#2563EB] dark:text-[#60A5FA]'
                    : 'text-[#5A6475] dark:text-[#929BAC]'
                }`}
              >
                <Icon className="h-5 w-5" />
                <span className="truncate">{item.label}</span>
              </button>
            );
          })}
        </div>
      </nav>

      <footer className="hidden md:block border-t border-[#DCE1EB] dark:border-[#252C3B] py-6">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 flex items-center justify-between text-xs text-[#5A6475] dark:text-[#929BAC]">
          <span>Arcade Hub · Kotlin + Jetpack Compose · Almacenamiento local Offline-First</span>
          <span className="font-mono tabular-nums">
            v{updaterConfig.appVersionName} (build {updaterConfig.appVersionCode})
          </span>
        </div>
      </footer>

      <ExportModal
        isOpen={exportOpen}
        onClose={() => setExportOpen(false)}
        visibleApps={filteredApps}
        allGames={apps.filter((a) => a.isDetectedGame)}
        appVersion={updaterConfig.appVersionName}
        onNotify={notify}
      />

      <GameDetailModal
        app={detailApp}
        onClose={() => setDetailAppId(null)}
        onLaunch={handleLaunch}
        onToggleFavorite={handleToggleFavorite}
        onToggleHidden={handleToggleHidden}
        onChangeCategory={handleChangeCategory}
      />

      {toast && (
        <div
          role="status"
          aria-live="polite"
          className="fixed bottom-20 md:bottom-6 left-1/2 -translate-x-1/2 z-50 px-4 py-2.5 rounded-xl bg-[#0F141E] dark:bg-[#F2F4F8] text-white dark:text-[#0F141E] text-sm font-medium shadow-xl whitespace-nowrap max-w-[90vw] truncate"
        >
          {toast}
        </div>
      )}
    </div>
  );
}
