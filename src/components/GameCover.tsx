import { useState } from 'react';
import { AppWindow, Disc3, Gamepad2 } from 'lucide-react';
import { InstalledApp } from '../types/arcade';

const ACCENT_STYLES: Record<
  InstalledApp['accentHue'],
  { bg: string; stroke: string; text: string }
> = {
  cobalt: {
    bg: 'from-[#16233D] via-[#0F172A] to-[#0B101B]',
    stroke: 'stroke-[#60A5FA]/30',
    text: 'text-[#DBEAFE]',
  },
  amber: {
    bg: 'from-[#332214] via-[#1E1712] to-[#120F0D]',
    stroke: 'stroke-[#F59E0B]/35',
    text: 'text-[#FEF3C7]',
  },
  emerald: {
    bg: 'from-[#112A24] via-[#0F1B1A] to-[#0A1111]',
    stroke: 'stroke-[#34D399]/30',
    text: 'text-[#D1FAE5]',
  },
  slate: {
    bg: 'from-[#222836] via-[#161B24] to-[#0D1016]',
    stroke: 'stroke-[#94A3B8]/30',
    text: 'text-[#E2E8F0]',
  },
  rose: {
    bg: 'from-[#321720] via-[#1D1216] to-[#110C0E]',
    stroke: 'stroke-[#FB7185]/35',
    text: 'text-[#FFE4E6]',
  },
  teal: {
    bg: 'from-[#12292E] via-[#0F1A1D] to-[#0A1012]',
    stroke: 'stroke-[#2DD4BF]/30',
    text: 'text-[#CCFBF1]',
  },
};

interface GameCoverProps {
  app: InstalledApp;
  className?: string;
}

export function GameCover({ app, className = '' }: GameCoverProps) {
  const [failed, setFailed] = useState(false);
  const accent = ACCENT_STYLES[app.accentHue];

  if (app.coverUrl && !failed) {
    return (
      <div className={`relative overflow-hidden bg-[#141820] ${className}`}>
        <img
          src={app.coverUrl}
          alt={app.label}
          referrerPolicy="no-referrer"
          onError={() => setFailed(true)}
          className="h-full w-full object-cover transition-transform duration-300 ease-[cubic-bezier(0.16,1,0.3,1)] group-hover:scale-[1.03]"
        />
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 bg-gradient-to-t from-black/55 via-black/10 to-transparent"
        />
      </div>
    );
  }

  return (
    <div
      className={`relative overflow-hidden bg-gradient-to-br ${accent.bg} flex items-center justify-center ${className}`}
    >
      <svg
        aria-hidden="true"
        viewBox="0 0 320 240"
        className="absolute inset-0 h-full w-full"
        fill="none"
      >
        <circle cx="252" cy="52" r="88" className={accent.stroke} strokeWidth="1.2" />
        <circle cx="252" cy="52" r="56" className={accent.stroke} strokeWidth="1" />
        <line x1="24" y1="196" x2="296" y2="196" className={accent.stroke} strokeWidth="1" />
        <line x1="24" y1="208" x2="180" y2="208" className={accent.stroke} strokeWidth="1" />
      </svg>

      <div className={`relative z-10 flex flex-col items-center gap-2 px-4 text-center ${accent.text}`}>
        {app.isDetectedGame ? (
          app.id === 'linea-cero' ? (
            <Disc3 className="h-9 w-9 opacity-85" />
          ) : (
            <Gamepad2 className="h-9 w-9 opacity-85" />
          )
        ) : (
          <AppWindow className="h-9 w-9 opacity-75" />
        )}
        <span className="font-display text-lg font-semibold tracking-tight leading-tight">
          {app.label}
        </span>
      </div>
    </div>
  );
}
