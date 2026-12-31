import { SlidersHorizontal, Star } from 'lucide-react';
import { InstalledApp } from '../types/arcade';
import { GameCover } from './GameCover';

const POSTER_THEMES: Record<
  InstalledApp['accentHue'],
  { border: string; glow: string; badge: string; ring: string }
> = {
  amber: {
    border: 'border-[#D97706]/45 dark:border-[#F59E0B]/40 hover:border-[#D97706] dark:hover:border-[#F59E0B]',
    glow: 'from-[#F59E0B]/24 via-transparent to-transparent dark:from-[#F59E0B]/22',
    badge: 'bg-[#0F141E]/75 text-white',
    ring: 'ring-[#F59E0B]/30',
  },
  cobalt: {
    border: 'border-[#2563EB]/45 dark:border-[#3B82F6]/40 hover:border-[#2563EB] dark:hover:border-[#60A5FA]',
    glow: 'from-[#3B82F6]/24 via-transparent to-transparent dark:from-[#3B82F6]/24',
    badge: 'bg-[#0F141E]/75 text-white',
    ring: 'ring-[#3B82F6]/30',
  },
  emerald: {
    border: 'border-[#059669]/45 dark:border-[#10B981]/40 hover:border-[#059669] dark:hover:border-[#34D399]',
    glow: 'from-[#10B981]/24 via-transparent to-transparent dark:from-[#10B981]/22',
    badge: 'bg-[#0F141E]/75 text-white',
    ring: 'ring-[#10B981]/30',
  },
  slate: {
    border: 'border-[#64748B]/40 dark:border-[#94A3B8]/35 hover:border-[#475569] dark:hover:border-[#CBD5E1]',
    glow: 'from-[#64748B]/20 via-transparent to-transparent dark:from-[#94A3B8]/20',
    badge: 'bg-[#0F141E]/75 text-white',
    ring: 'ring-[#94A3B8]/25',
  },
  rose: {
    border: 'border-[#E11D48]/45 dark:border-[#FB7185]/40 hover:border-[#E11D48] dark:hover:border-[#FB7185]',
    glow: 'from-[#F43F5E]/22 via-transparent to-transparent dark:from-[#FB7185]/22',
    badge: 'bg-[#0F141E]/75 text-white',
    ring: 'ring-[#FB7185]/30',
  },
  teal: {
    border: 'border-[#0D9488]/45 dark:border-[#2DD4BF]/40 hover:border-[#0D9488] dark:hover:border-[#2DD4BF]',
    glow: 'from-[#14B8A6]/22 via-transparent to-transparent dark:from-[#2DD4BF]/22',
    badge: 'bg-[#0F141E]/75 text-white',
    ring: 'ring-[#2DD4BF]/30',
  },
};

export function getAccentHex(hue: InstalledApp['accentHue']): string {
  switch (hue) {
    case 'amber':
      return '#D97706';
    case 'cobalt':
      return '#2563EB';
    case 'emerald':
      return '#059669';
    case 'rose':
      return '#E11D48';
    case 'teal':
      return '#0D9488';
    case 'slate':
    default:
      return '#475569';
  }
}

interface ConsoleCardProps {
  app: InstalledApp;
  onLaunch: (app: InstalledApp) => void;
  onToggleFavorite: (id: string) => void;
  onOpenDetails: (id: string) => void;
  className?: string;
  hideDetailsButton?: boolean;
}

export function ConsoleCard({
  app,
  onLaunch,
  onToggleFavorite,
  onOpenDetails,
  className = '',
  hideDetailsButton = false,
}: ConsoleCardProps) {
  const theme = POSTER_THEMES[app.accentHue];

  return (
    <article
      onClick={() => onLaunch(app)}
      role="button"
      tabIndex={0}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          onLaunch(app);
        }
      }}
      className={`group relative cursor-pointer select-none rounded-3xl overflow-hidden border bg-white dark:bg-[#141820] ${theme.border} shadow-md hover:shadow-xl transition-[transform,border-color,box-shadow] duration-150 focus-visible:outline-none focus-visible:ring-2 ${theme.ring} ${className}`}
    >
      {/* Poster cover with high-quality centered visual */}
      <div className="relative aspect-[4/3] w-full overflow-hidden">
        <GameCover app={app} className="h-full w-full" />
        <div
          aria-hidden="true"
          className={`pointer-events-none absolute inset-0 bg-gradient-to-b ${theme.glow}`}
        />

        {/* Top bar: discreet play count badge + favorite star */}
        <div className="absolute top-3 left-3 right-3 flex items-center justify-between gap-2 z-10">
          <span
            className={`px-2.5 py-1 rounded-lg text-[11px] font-mono font-semibold tabular-nums backdrop-blur-md ${theme.badge}`}
          >
            {app.launchCount}x
          </span>

          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                onToggleFavorite(app.id);
              }}
              aria-label={app.isFavorite ? 'Quitar de favoritos' : 'Agregar a favoritos'}
              className="h-9 w-9 flex items-center justify-center rounded-xl bg-[#0F141E]/65 backdrop-blur-md text-white hover:bg-[#0F141E]/85 transition-colors"
            >
              <Star
                className={`h-4 w-4 ${app.isFavorite ? 'fill-[#FBBF24] text-[#FBBF24]' : 'text-white/90'}`}
              />
            </button>
            {!hideDetailsButton && (
              <button
                type="button"
                onClick={(e) => {
                  e.stopPropagation();
                  onOpenDetails(app.id);
                }}
                aria-label={`Opciones de ${app.label}`}
                className="h-9 w-9 flex items-center justify-center rounded-xl bg-[#0F141E]/65 backdrop-blur-md text-white/90 hover:bg-[#0F141E]/85 transition-colors"
              >
                <SlidersHorizontal className="h-4 w-4" />
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Bottom poster info */}
      <div className="relative px-4 py-3.5 flex items-center justify-between gap-3 bg-white dark:bg-[#141820]">
        <div className="min-w-0">
          <h3 className="font-display text-lg font-bold tracking-tight truncate text-[#0F141E] dark:text-[#F2F4F8]">
            {app.label}
          </h3>
          <p className="text-xs text-[#5A6475] dark:text-[#929BAC] tabular-nums mt-0.5 truncate">
            {app.category} · {(app.totalMinutesPlayed / 60).toFixed(1)} h · v{app.versionName}
          </p>
        </div>
        <span className="text-xs font-semibold text-[#2563EB] dark:text-[#60A5FA] shrink-0">
          Jugar
        </span>
      </div>
    </article>
  );
}
