import { Download } from 'lucide-react';
import { InstalledApp } from '../types/arcade';
import { GameCover } from './GameCover';

interface StatsViewProps {
  apps: InstalledApp[];
  onOpenExport: () => void;
  onSelectApp: (app: InstalledApp) => void;
}

export function StatsView({ apps, onOpenExport, onSelectApp }: StatsViewProps) {
  const games = apps.filter((a) => a.isDetectedGame);
  const totalMinutes = games.reduce((sum, a) => sum + a.totalMinutesPlayed, 0);
  const totalHours = (totalMinutes / 60).toFixed(1);
  const totalLaunches = games.reduce((sum, a) => sum + a.launchCount, 0);
  const totalFavorites = games.filter((a) => a.isFavorite).length;
  const totalSizeGb = (games.reduce((sum, a) => sum + a.sizeMb, 0) / 1024).toFixed(1);

  const ranked = [...games].sort((a, b) => b.totalMinutesPlayed - a.totalMinutesPlayed);
  const maxMinutes = Math.max(1, ranked[0]?.totalMinutesPlayed ?? 1);

  const categoryTotals = Array.from(
    games.reduce((map, game) => {
      map.set(game.category, (map.get(game.category) ?? 0) + game.totalMinutesPlayed);
      return map;
    }, new Map<string, number>())
  ).sort((a, b) => b[1] - a[1]);

  return (
    <section className="space-y-10">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl sm:text-4xl font-bold tracking-tight text-balance">
            Estadísticas locales
          </h1>
          <p className="text-sm text-[#5A6475] dark:text-[#929BAC] mt-1.5">
            Datos guardados exclusivamente en el dispositivo mediante almacenamiento local.
          </p>
        </div>
        <button
          type="button"
          onClick={onOpenExport}
          className="inline-flex items-center gap-2 min-h-[42px] px-4 py-2 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-sm font-medium hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] transition-colors whitespace-nowrap shrink-0"
        >
          <Download className="h-4 w-4" />
          Exportar reporte PDF
        </button>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        {[
          { label: 'Horas acumuladas', value: `${totalHours} h`, detail: `${games.length} juegos detectados` },
          { label: 'Inicios totales', value: String(totalLaunches), detail: 'Registrados localmente' },
          { label: 'Favoritos', value: String(totalFavorites), detail: 'Fijados al inicio' },
          { label: 'Almacenamiento', value: `${totalSizeGb} GB`, detail: 'Tamaño estimado de catálogo' },
        ].map((metric) => (
          <div
            key={metric.label}
            className="rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] p-5"
          >
            <div className="text-xs text-[#5A6475] dark:text-[#929BAC]">{metric.label}</div>
            <div className="font-display text-3xl font-bold tabular-nums mt-2 tracking-tight">
              {metric.value}
            </div>
            <div className="text-xs text-[#5A6475] dark:text-[#929BAC] mt-1">{metric.detail}</div>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
        <div className="lg:col-span-7 space-y-4">
          <h2 className="font-display text-xl font-bold tracking-tight">Títulos más jugados</h2>
          <div className="divide-y divide-[#DCE1EB] dark:divide-[#252C3B] border-y border-[#DCE1EB] dark:border-[#252C3B]">
            {ranked.map((game, index) => {
              const widthPct = Math.round((game.totalMinutesPlayed / maxMinutes) * 100);
              return (
                <button
                  key={game.id}
                  type="button"
                  onClick={() => onSelectApp(game)}
                  className="w-full py-3.5 flex items-center gap-4 text-left hover:bg-[#EBEEF4]/60 dark:hover:bg-[#141820] transition-colors px-2 -mx-2 rounded-xl"
                >
                  <span className="w-6 text-sm font-mono tabular-nums text-[#5A6475] dark:text-[#929BAC]">
                    {String(index + 1).padStart(2, '0')}
                  </span>
                  <div className="h-12 w-16 rounded-lg overflow-hidden shrink-0">
                    <GameCover app={game} className="h-full w-full" />
                  </div>
                  <div className="flex-1 min-w-0">
                    <div className="flex items-baseline justify-between gap-3">
                      <span className="font-medium truncate">{game.label}</span>
                      <span className="text-sm font-mono tabular-nums text-[#0F141E] dark:text-[#F2F4F8] shrink-0">
                        {(game.totalMinutesPlayed / 60).toFixed(1)} h
                      </span>
                    </div>
                    <div className="flex items-center justify-between gap-3 text-xs text-[#5A6475] dark:text-[#929BAC] mt-0.5">
                      <span>
                        {game.category} · {game.launchCount} inicios
                      </span>
                      <span className="font-mono tabular-nums">{widthPct}%</span>
                    </div>
                    <div className="mt-2 h-1.5 w-full rounded-full bg-[#DCE1EB] dark:bg-[#1B202B] overflow-hidden">
                      <div
                        className="h-full rounded-full bg-[#2563EB] dark:bg-[#3B82F6] transition-transform origin-left"
                        style={{ width: `${widthPct}%` }}
                      />
                    </div>
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        <div className="lg:col-span-5 space-y-4">
          <h2 className="font-display text-xl font-bold tracking-tight">Tiempo por categoría</h2>
          <div className="rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] p-6 space-y-5">
            {categoryTotals.map(([category, minutes]) => {
              const pct = totalMinutes > 0 ? Math.round((minutes / totalMinutes) * 100) : 0;
              return (
                <div key={category} className="space-y-1.5">
                  <div className="flex items-baseline justify-between text-sm">
                    <span className="font-medium">{category}</span>
                    <span className="font-mono text-xs tabular-nums text-[#5A6475] dark:text-[#929BAC]">
                      {(minutes / 60).toFixed(1)} h · {pct}%
                    </span>
                  </div>
                  <div className="h-2 w-full rounded-full bg-[#EBEEF4] dark:bg-[#1B202B] overflow-hidden">
                    <div
                      className="h-full rounded-full bg-[#2563EB] dark:bg-[#3B82F6]"
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </section>
  );
}
