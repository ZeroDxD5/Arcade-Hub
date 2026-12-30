import { Eye, EyeOff, Play, Star, X } from 'lucide-react';
import { GAME_CATEGORIES } from '../data/catalog';
import { GameCategory, InstalledApp } from '../types/arcade';
import { GameCover } from './GameCover';

interface GameDetailModalProps {
  app: InstalledApp | null;
  onClose: () => void;
  onLaunch: (app: InstalledApp) => void;
  onToggleFavorite: (id: string) => void;
  onToggleHidden: (id: string) => void;
  onChangeCategory: (id: string, category: GameCategory) => void;
}

export function GameDetailModal({
  app,
  onClose,
  onLaunch,
  onToggleFavorite,
  onToggleHidden,
  onChangeCategory,
}: GameDetailModalProps) {
  if (!app) return null;

  const lastPlayedLabel = app.lastLaunchedIso
    ? new Date(app.lastLaunchedIso).toLocaleDateString('es-AR', {
        day: '2-digit',
        month: 'short',
        year: 'numeric',
      })
    : 'Sin inicios registrados';

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="game-detail-title"
    >
      <div className="w-full max-w-xl rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-[#0F141E] dark:text-[#F2F4F8] shadow-2xl overflow-hidden">
        <div className="relative h-56 w-full">
          <GameCover app={app} className="h-full w-full" />
          <button
            type="button"
            onClick={onClose}
            aria-label="Cerrar"
            className="absolute top-3 right-3 h-10 w-10 flex items-center justify-center rounded-xl bg-black/55 text-white hover:bg-black/75 transition-colors"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="p-6 space-y-5">
          <div className="flex items-start justify-between gap-4">
            <div className="min-w-0">
              <p className="text-xs text-[#5A6475] dark:text-[#929BAC]">
                {app.category} · v{app.versionName} · {app.sizeMb} MB
              </p>
              <h2
                id="game-detail-title"
                className="font-display text-2xl font-bold tracking-tight mt-1 truncate"
              >
                {app.label}
              </h2>
              <p className="text-xs font-mono text-[#5A6475] dark:text-[#929BAC] mt-1 truncate">
                {app.packageName}
              </p>
            </div>
            <button
              type="button"
              onClick={() => onToggleFavorite(app.id)}
              className={`min-h-[42px] px-3.5 rounded-xl border text-sm font-medium inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 transition-colors ${
                app.isFavorite
                  ? 'border-[#D97706]/40 bg-[#D97706]/10 text-[#B45309] dark:text-[#FBBF24]'
                  : 'border-[#DCE1EB] dark:border-[#252C3B] text-[#5A6475] dark:text-[#929BAC] hover:text-[#0F141E] dark:hover:text-[#F2F4F8]'
              }`}
            >
              <Star className={`h-4 w-4 ${app.isFavorite ? 'fill-current' : ''}`} />
              {app.isFavorite ? 'Favorito' : 'Marcar'}
            </button>
          </div>

          <p className="text-sm leading-relaxed text-[#424C5E] dark:text-[#B6BECC]">
            {app.summary}
          </p>

          <div className="grid grid-cols-3 gap-4 py-4 border-y border-[#DCE1EB] dark:border-[#252C3B]">
            <div>
              <div className="text-xs text-[#5A6475] dark:text-[#929BAC]">Inicios</div>
              <div className="font-display text-xl font-bold tabular-nums mt-0.5">
                {app.launchCount}
              </div>
            </div>
            <div>
              <div className="text-xs text-[#5A6475] dark:text-[#929BAC]">Tiempo jugado</div>
              <div className="font-display text-xl font-bold tabular-nums mt-0.5">
                {(app.totalMinutesPlayed / 60).toFixed(1)} h
              </div>
            </div>
            <div>
              <div className="text-xs text-[#5A6475] dark:text-[#929BAC]">Última sesión</div>
              <div className="text-sm font-medium mt-1.5">{lastPlayedLabel}</div>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 items-end">
            <div>
              <label
                htmlFor="detail-category-select"
                className="block text-xs font-medium text-[#5A6475] dark:text-[#929BAC] mb-1.5"
              >
                Categoría local (DataStore)
              </label>
              <select
                id="detail-category-select"
                value={app.category}
                onChange={(e) => onChangeCategory(app.id, e.target.value as GameCategory)}
                className="w-full h-11 px-3 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9] dark:bg-[#0B0D11] text-sm focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
              >
                {GAME_CATEGORIES.map((cat) => (
                  <option key={cat} value={cat}>
                    {cat}
                  </option>
                ))}
              </select>
            </div>

            <button
              type="button"
              onClick={() => onToggleHidden(app.id)}
              className="h-11 px-4 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9] dark:bg-[#0B0D11] text-sm font-medium inline-flex items-center justify-center gap-2 hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors whitespace-nowrap"
            >
              {app.isHidden ? <Eye className="h-4 w-4" /> : <EyeOff className="h-4 w-4" />}
              {app.isHidden ? 'Mostrar en biblioteca' : 'Ocultar de biblioteca'}
            </button>
          </div>

          <div className="pt-2 flex items-center justify-end gap-3">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] px-4 py-2 rounded-xl text-sm font-medium text-[#5A6475] dark:text-[#929BAC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors"
            >
              Cerrar
            </button>
            <button
              type="button"
              onClick={() => {
                onLaunch(app);
                onClose();
              }}
              className="inline-flex items-center gap-2 min-h-[44px] px-5 py-2.5 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-sm font-semibold hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] transition-colors"
            >
              <Play className="h-4 w-4 fill-current" />
              Iniciar ahora
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
