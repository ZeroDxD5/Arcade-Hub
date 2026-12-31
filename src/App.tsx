/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import { useEffect, useMemo, useState } from 'react';
import {
  BarChart3,
  Code2,
  GalleryHorizontal,
  Gamepad2,
  LayoutGrid,
  Moon,
  Plus,
  RefreshCw,
  Search,
  Star,
  Sun,
} from 'lucide-react';
import { AddGameModal } from './components/AddGameModal';
import { AndroidCodeView } from './components/AndroidCodeView';
import { ConsoleCard } from './components/ConsoleCard';
import { ConsoleCarousel } from './components/ConsoleCarousel';
import { ExportModal } from './components/ExportModal';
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
  apps: 'arcade_hub_apps_v2',
  theme: 'arcade_hub_theme_v1',
  viewMode: 'arcade_hub_view_mode_v1',
  updater: 'arcade_hub_updater_v1',
};

const DEFAULT_UPDATER_CONFIG: UpdaterConfig = {
  appVersionName: '1.0.0',
  appVersionCode: 1,
  releaseUrl: 'https://api.github.com/repos/TU_USUARIO/TU_REPO/releases/latest',
  updateToken: '',
};

function readStoredApps(): InstalledApp[] {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEYS.apps);
    if (!raw) return INITIAL_INSTALLED_APPS;
    const parsed = JSON.parse(raw) as InstalledApp[];
    return parsed.map((item) => ({
      ...item,
      isInLibrary:
        typeof item.isInLibrary === 'boolean' ? item.isInLibrary : item.isDetectedGame,
    }));
  } catch {
    return INITIAL_INSTALLED_APPS;
  }
}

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
  const [apps, setApps] = useState<InstalledApp[]>(readStoredApps);
  const [theme, setTheme] = useState<ThemeMode>(() =>
    readStored<ThemeMode>(STORAGE_KEYS.theme, 'dark')
  );
  const [viewMode, setViewMode] = useState<ViewMode>(() =>
    readStored<ViewMode>(STORAGE_KEYS.viewMode, 'grid')
  );
  const [updaterConfig, setUpdaterConfig] = useState<UpdaterConfig>(() =>
    readStored<UpdaterConfig>(STORAGE_KEYS.updater, DEFAULT_UPDATER_CONFIG)
  );

  const [searchQuery, setSearchQuery] = useState('');
  const [favoritesOnly, setFavoritesOnly] = useState(false);
  const [selectedCategory, setSelectedCategory] = useState<string>('Todas');
  const [addGameOpen, setAddGameOpen] = useState(false);
  const [exportOpen, setExportOpen] = useState(false);
  const [detailAppId, setDetailAppId] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);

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
      window.localStorage.setItem(STORAGE_KEYS.updater, JSON.stringify(updaterConfig));
    } catch {
      // Ignorar errores de cuota local
    }
  }, [updaterConfig]);

  const notify = (message: string) => {
    setToast(message);
    window.setTimeout(() => {
      setToast((current) => (current === message ? null : current));
    }, 2800);
  };

  const libraryApps = useMemo(() => apps.filter((a) => a.isInLibrary), [apps]);

  const availableCategories = useMemo(() => {
    const unique = Array.from(new Set(libraryApps.map((a) => a.category))).sort();
    return ['Todas', ...unique];
  }, [libraryApps]);

  const filteredApps = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return libraryApps
      .filter((app) => {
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
  }, [libraryApps, favoritesOnly, selectedCategory, searchQuery]);

  const detailApp = useMemo(
    () => apps.find((a) => a.id === detailAppId) ?? null,
    [apps, detailAppId]
  );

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
    notify(`Iniciando ${app.label}`);
  };

  const handleToggleFavorite = (id: string) => {
    setApps((prev) =>
      prev.map((item) => (item.id === id ? { ...item, isFavorite: !item.isFavorite } : item))
    );
  };

  const handleToggleLibrary = (id: string, include: boolean) => {
    setApps((prev) =>
      prev.map((item) => (item.id === id ? { ...item, isInLibrary: include } : item))
    );
  };

  const handleToggleHiddenFromDetail = (id: string) => {
    const target = apps.find((a) => a.id === id);
    if (!target) return;
    handleToggleLibrary(id, !target.isInLibrary);
    notify(
      target.isInLibrary
        ? `${target.label} quitado de tu biblioteca.`
        : `${target.label} agregado a tu biblioteca.`
    );
  };

  const handleChangeCategory = (id: string, category: GameCategory) => {
    setApps((prev) => prev.map((item) => (item.id === id ? { ...item, category } : item)));
    notify(`Categoría actualizada a ${category}.`);
  };

  const handleReload = () => {
    setApps(readStoredApps());
    notify('Biblioteca recargada.');
  };

  const handleInstantViewToggle = () => {
    setViewMode((prev) => (prev === 'grid' ? 'carousel' : 'grid'));
  };

  const navItems: Array<{ id: NavSection; label: string; icon: typeof Gamepad2 }> = [
    { id: 'library', label: 'Biblioteca', icon: Gamepad2 },
    { id: 'stats', label: 'Estadísticas', icon: BarChart3 },
    { id: 'updater', label: 'Actualizaciones', icon: RefreshCw },
    { id: 'android', label: 'Android', icon: Code2 },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-[#F4F6F9] dark:bg-[#0B0D11] text-[#0F141E] dark:text-[#F2F4F8]">
      {/* Cabecera limpia: solo título "Arcade Hub" protagonista, navegación, tema y recargar (sin subtítulo ni PDF) */}
      <header className="sticky top-0 z-30 border-b border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9]/92 dark:bg-[#0B0D11]/92 backdrop-blur-md">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-8">
          <button
            type="button"
            onClick={() => setSection('library')}
            className="font-display text-2xl font-bold tracking-tight text-[#0F141E] dark:text-[#F2F4F8] whitespace-nowrap shrink-0"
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
                  className={`relative py-1 whitespace-nowrap shrink-0 ${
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

          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={() => setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'))}
              aria-label={theme === 'dark' ? 'Cambiar a modo claro' : 'Cambiar a modo oscuro'}
              className="h-10 w-10 flex items-center justify-center rounded-xl text-[#424C5E] dark:text-[#B6BECC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors"
            >
              {theme === 'dark' ? <Sun className="h-5 w-5" /> : <Moon className="h-5 w-5" />}
            </button>
            <button
              type="button"
              onClick={handleReload}
              aria-label="Recargar biblioteca"
              className="h-10 w-10 flex items-center justify-center rounded-xl text-[#424C5E] dark:text-[#B6BECC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors"
            >
              <RefreshCw className="h-5 w-5" />
            </button>
          </div>
        </div>
      </header>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 pt-6 pb-24 md:pb-14">
        {section === 'library' && (
          <div className="space-y-6">
            {/* Barra de búsqueda, Favoritos, cambio instantáneo de vista y "+ Agregar juego" */}
            <section className="space-y-3.5">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="relative flex-1 max-w-md">
                  <Search
                    aria-hidden="true"
                    className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-[#5A6475] dark:text-[#929BAC]"
                  />
                  <input
                    type="search"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Buscar en tu biblioteca..."
                    aria-label="Buscar en tu biblioteca"
                    className="w-full h-11 pl-10 pr-4 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-sm placeholder:text-[#5A6475] dark:placeholder:text-[#7E8799] focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
                  />
                </div>

                <div className="flex items-center justify-between sm:justify-end gap-2">
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setFavoritesOnly((prev) => !prev)}
                      className={`inline-flex items-center gap-1.5 h-11 px-4 rounded-xl border text-sm font-medium whitespace-nowrap shrink-0 ${
                        favoritesOnly
                          ? 'border-[#D97706]/50 bg-[#D97706]/12 text-[#B45309] dark:text-[#FBBF24]'
                          : 'border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-[#424C5E] dark:text-[#B6BECC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B]'
                      }`}
                    >
                      <Star className={`h-4 w-4 ${favoritesOnly ? 'fill-current' : ''}`} />
                      Favoritos
                    </button>

                    {/* Cambio de vista instantáneo (sin animaciones lentas ni lag) */}
                    <button
                      type="button"
                      onClick={handleInstantViewToggle}
                      aria-label={
                        viewMode === 'grid'
                          ? 'Cambiar a vista de carrusel'
                          : 'Cambiar a vista de cuadrícula'
                      }
                      title={viewMode === 'grid' ? 'Cambiar a carrusel' : 'Cambiar a cuadrícula'}
                      className="h-11 px-3.5 inline-flex items-center gap-2 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-sm font-medium text-[#0F141E] dark:text-[#F2F4F8] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] whitespace-nowrap shrink-0"
                    >
                      {viewMode === 'grid' ? (
                        <GalleryHorizontal className="h-4 w-4" />
                      ) : (
                        <LayoutGrid className="h-4 w-4" />
                      )}
                      <span className="hidden sm:inline">
                        {viewMode === 'grid' ? 'Carrusel' : 'Cuadrícula'}
                      </span>
                    </button>
                  </div>

                  {/* Botón destacado "+ Agregar juego" */}
                  <button
                    type="button"
                    onClick={() => setAddGameOpen(true)}
                    className="h-11 px-4 inline-flex items-center gap-2 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-sm font-semibold hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] whitespace-nowrap shrink-0"
                  >
                    <Plus className="h-4 w-4 stroke-[2.5]" />
                    Agregar juego
                  </button>
                </div>
              </div>

              {/* Categorías */}
              <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
                {availableCategories.map((category) => {
                  const active = selectedCategory === category;
                  return (
                    <button
                      key={category}
                      type="button"
                      onClick={() => setSelectedCategory(category)}
                      className={`h-9 px-3.5 rounded-lg text-xs font-medium whitespace-nowrap shrink-0 ${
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

            {/* Visualización Consola: Cuadrícula Póster (2–3 columnas) o Carrusel Switch/PlayStation */}
            {filteredApps.length === 0 ? (
              <div className="rounded-3xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] p-12 text-center space-y-4">
                <h1 className="font-display text-2xl font-bold">Sin juegos en esta vista</h1>
                <p className="text-sm text-[#5A6475] dark:text-[#929BAC] max-w-md mx-auto">
                  Tocá &ldquo;Agregar juego&rdquo; para sumar apps instaladas a tu biblioteca o limpiá los filtros activos.
                </p>
                <div className="flex flex-wrap items-center justify-center gap-3 pt-1">
                  <button
                    type="button"
                    onClick={() => setAddGameOpen(true)}
                    className="h-11 px-5 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-sm font-semibold inline-flex items-center gap-2"
                  >
                    <Plus className="h-4 w-4" />
                    Agregar juego
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setSearchQuery('');
                      setFavoritesOnly(false);
                      setSelectedCategory('Todas');
                    }}
                    className="h-11 px-4 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] text-sm font-medium hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B]"
                  >
                    Limpiar filtros
                  </button>
                </div>
              </div>
            ) : viewMode === 'carousel' ? (
              <ConsoleCarousel
                games={filteredApps}
                onLaunch={handleLaunch}
                onToggleFavorite={handleToggleFavorite}
                onOpenDetails={(id) => setDetailAppId(id)}
              />
            ) : (
              <section className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
                {filteredApps.map((app) => (
                  <ConsoleCard
                    key={app.id}
                    app={app}
                    onLaunch={handleLaunch}
                    onToggleFavorite={handleToggleFavorite}
                    onOpenDetails={(id) => setDetailAppId(id)}
                  />
                ))}
              </section>
            )}
          </div>
        )}

        {section === 'stats' && (
          <StatsView
            apps={libraryApps}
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
                className={`flex flex-col items-center justify-center gap-1 text-[10px] font-medium ${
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

      <AddGameModal
        isOpen={addGameOpen}
        apps={apps}
        onToggleLibrary={handleToggleLibrary}
        onClose={() => setAddGameOpen(false)}
      />

      <ExportModal
        isOpen={exportOpen}
        onClose={() => setExportOpen(false)}
        visibleApps={filteredApps}
        allGames={libraryApps}
        appVersion={updaterConfig.appVersionName}
        onNotify={notify}
      />

      <GameDetailModal
        app={detailApp ? { ...detailApp, isHidden: !detailApp.isInLibrary } : null}
        onClose={() => setDetailAppId(null)}
        onLaunch={handleLaunch}
        onToggleFavorite={handleToggleFavorite}
        onToggleHidden={handleToggleHiddenFromDetail}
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
