import { useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, Play, SlidersHorizontal, Star } from 'lucide-react';
import { InstalledApp } from '../types/arcade';
import { getAccentHex } from './ConsoleCard';
import { GameCover } from './GameCover';

interface ConsoleCarouselProps {
  games: InstalledApp[];
  onLaunch: (app: InstalledApp) => void;
  onToggleFavorite: (id: string) => void;
  onOpenDetails: (id: string) => void;
}

export function ConsoleCarousel({
  games,
  onLaunch,
  onToggleFavorite,
  onOpenDetails,
}: ConsoleCarouselProps) {
  const [activeIndex, setActiveIndex] = useState(0);

  const safeIndex = games.length === 0 ? 0 : Math.min(activeIndex, games.length - 1);
  const activeGame = games[safeIndex];

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.target instanceof HTMLInputElement || e.target instanceof HTMLTextAreaElement) return;
      if (e.key === 'ArrowRight') {
        setActiveIndex((prev) => (prev + 1) % games.length);
      } else if (e.key === 'ArrowLeft') {
        setActiveIndex((prev) => (prev - 1 + games.length) % games.length);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [games.length]);

  if (!activeGame) return null;

  const accentHex = getAccentHex(activeGame.accentHue);
  const prevIndex = (safeIndex - 1 + games.length) % games.length;
  const nextIndex = (safeIndex + 1) % games.length;

  const prevGame = games.length > 1 ? games[prevIndex] : null;
  const nextGame = games.length > 2 ? games[nextIndex] : null;

  return (
    <section className="relative rounded-3xl overflow-hidden border border-[#DCE1EB] dark:border-[#252C3B] bg-[#0E1219] min-h-[520px] flex flex-col justify-between p-6 sm:p-10">
      {/* Dynamic blurred console backdrop */}
      {activeGame.coverUrl ? (
        <img
          src={activeGame.coverUrl}
          alt=""
          aria-hidden="true"
          referrerPolicy="no-referrer"
          className="pointer-events-none absolute inset-0 h-full w-full object-cover scale-110 blur-3xl opacity-45"
        />
      ) : null}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0"
        style={{
          background: `radial-gradient(circle at 50% 35%, ${accentHex}55 0%, rgba(11,13,17,0.88) 65%, rgba(11,13,17,0.96) 100%)`,
        }}
      />

      {/* Top row inside carousel */}
      <div className="relative z-10 flex items-center justify-between gap-4 text-xs text-white/75 tabular-nums">
        <span>
          {String(safeIndex + 1).padStart(2, '0')} / {String(games.length).padStart(2, '0')}
        </span>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => onToggleFavorite(activeGame.id)}
            aria-label={activeGame.isFavorite ? 'Quitar de favoritos' : 'Agregar a favoritos'}
            className="h-10 w-10 flex items-center justify-center rounded-xl bg-white/10 hover:bg-white/20 text-white transition-colors"
          >
            <Star
              className={`h-4 w-4 ${activeGame.isFavorite ? 'fill-[#FBBF24] text-[#FBBF24]' : ''}`}
            />
          </button>
          <button
            type="button"
            onClick={() => onOpenDetails(activeGame.id)}
            aria-label={`Opciones de ${activeGame.label}`}
            className="h-10 w-10 flex items-center justify-center rounded-xl bg-white/10 hover:bg-white/20 text-white transition-colors"
          >
            <SlidersHorizontal className="h-4 w-4" />
          </button>
        </div>
      </div>

      {/* Enlarged centered card flanked by side cards (Switch / PlayStation style) */}
      <div className="relative z-10 my-6 flex items-center justify-center gap-4 sm:gap-8">
        <button
          type="button"
          onClick={() => setActiveIndex(prevIndex)}
          aria-label="Juego anterior"
          className="h-11 w-11 rounded-full bg-white/10 hover:bg-white/20 text-white flex items-center justify-center shrink-0 transition-colors"
        >
          <ChevronLeft className="h-5 w-5" />
        </button>

        <div className="flex-1 flex items-center justify-center gap-5 sm:gap-8 max-w-4xl">
          {prevGame && (
            <button
              type="button"
              onClick={() => setActiveIndex(prevIndex)}
              aria-label={`Enfocar ${prevGame.label}`}
              className="hidden md:block w-52 aspect-[4/3] rounded-2xl overflow-hidden opacity-55 hover:opacity-80 scale-90 border border-white/15 shrink-0 transition-opacity"
            >
              <GameCover app={prevGame} className="h-full w-full" />
            </button>
          )}

          <button
            type="button"
            onClick={() => onLaunch(activeGame)}
            aria-label={`Jugar ${activeGame.label}`}
            className="relative w-full max-w-[440px] aspect-[4/3] rounded-3xl overflow-hidden border-2 shadow-2xl shrink-0 focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-white/40"
            style={{
              borderColor: accentHex,
              boxShadow: `0 25px 60px -15px ${accentHex}80`,
            }}
          >
            <GameCover app={activeGame} className="h-full w-full" />
            <div className="absolute top-3.5 left-3.5 px-2.5 py-1 rounded-lg bg-black/65 backdrop-blur-md text-white text-xs font-mono font-semibold tabular-nums">
              {activeGame.launchCount}x
            </div>
          </button>

          {nextGame && (
            <button
              type="button"
              onClick={() => setActiveIndex(nextIndex)}
              aria-label={`Enfocar ${nextGame.label}`}
              className="hidden md:block w-52 aspect-[4/3] rounded-2xl overflow-hidden opacity-55 hover:opacity-80 scale-90 border border-white/15 shrink-0 transition-opacity"
            >
              <GameCover app={nextGame} className="h-full w-full" />
            </button>
          )}
        </div>

        <button
          type="button"
          onClick={() => setActiveIndex(nextIndex)}
          aria-label="Siguiente juego"
          className="h-11 w-11 rounded-full bg-white/10 hover:bg-white/20 text-white flex items-center justify-center shrink-0 transition-colors"
        >
          <ChevronRight className="h-5 w-5" />
        </button>
      </div>

      {/* Focused game title + large bottom JUGAR button */}
      <div className="relative z-10 flex flex-col items-center text-center gap-4 max-w-md mx-auto w-full">
        <div>
          <h2 className="font-display text-3xl sm:text-4xl font-bold tracking-tight text-white">
            {activeGame.label}
          </h2>
          <p className="text-sm text-white/75 tabular-nums mt-1">
            {activeGame.category} · {activeGame.launchCount} partidas ·{' '}
            {(activeGame.totalMinutesPlayed / 60).toFixed(1)} h
          </p>
        </div>

        <button
          type="button"
          onClick={() => onLaunch(activeGame)}
          className="w-full h-14 rounded-2xl text-white font-display text-lg font-bold tracking-wide inline-flex items-center justify-center gap-2.5 shadow-xl active:scale-[0.99] transition-transform"
          style={{ backgroundColor: accentHex }}
        >
          <Play className="h-5 w-5 fill-current" />
          JUGAR
        </button>
      </div>
    </section>
  );
}
