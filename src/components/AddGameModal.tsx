import { useMemo, useState } from 'react';
import { Check, Search, X } from 'lucide-react';
import { InstalledApp } from '../types/arcade';
import { GameCover } from './GameCover';

interface AddGameModalProps {
  isOpen: boolean;
  apps: InstalledApp[];
  onToggleLibrary: (id: string, include: boolean) => void;
  onClose: () => void;
}

export function AddGameModal({ isOpen, apps, onToggleLibrary, onClose }: AddGameModalProps) {
  const [query, setQuery] = useState('');

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return [...apps]
      .filter(
        (app) =>
          !q ||
          app.label.toLowerCase().includes(q) ||
          app.packageName.toLowerCase().includes(q) ||
          app.category.toLowerCase().includes(q)
      )
      .sort((a, b) => {
        if (a.isInLibrary !== b.isInLibrary) return a.isInLibrary ? -1 : 1;
        return a.label.localeCompare(b.label, 'es');
      });
  }, [apps, query]);

  if (!isOpen) return null;

  const selectedCount = apps.filter((a) => a.isInLibrary).length;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/65 backdrop-blur-sm p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="add-game-modal-title"
    >
      <div className="w-full max-w-xl max-h-[85vh] flex flex-col rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-[#0F141E] dark:text-[#F2F4F8] shadow-2xl overflow-hidden">
        <div className="flex items-center justify-between px-6 py-4 border-b border-[#DCE1EB] dark:border-[#252C3B] shrink-0">
          <div>
            <h2 id="add-game-modal-title" className="font-display text-xl font-bold tracking-tight">
              Agregar juego
            </h2>
            <p className="text-xs text-[#5A6475] dark:text-[#929BAC] mt-0.5 tabular-nums">
              {selectedCount} de {apps.length} apps seleccionadas en tu biblioteca
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Cerrar"
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl text-[#5A6475] dark:text-[#929BAC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="px-6 pt-4 pb-3 shrink-0">
          <div className="relative">
            <Search
              aria-hidden="true"
              className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-[#5A6475] dark:text-[#929BAC]"
            />
            <input
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Buscar entre todas las apps instaladas..."
              aria-label="Buscar entre todas las apps instaladas"
              className="w-full h-11 pl-10 pr-4 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9] dark:bg-[#0B0D11] text-sm placeholder:text-[#5A6475] dark:placeholder:text-[#7E8799] focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
            />
          </div>
        </div>

        <div className="flex-1 overflow-y-auto px-4 pb-4 space-y-1">
          {filtered.length === 0 ? (
            <div className="py-12 text-center text-sm text-[#5A6475] dark:text-[#929BAC]">
              No se encontraron aplicaciones para &ldquo;{query}&rdquo;.
            </div>
          ) : (
            filtered.map((app) => (
              <button
                key={app.id}
                type="button"
                onClick={() => onToggleLibrary(app.id, !app.isInLibrary)}
                className={`w-full flex items-center gap-3.5 p-2.5 rounded-xl text-left transition-colors ${
                  app.isInLibrary
                    ? 'bg-[#2563EB]/8 dark:bg-[#3B82F6]/12 hover:bg-[#2563EB]/12 dark:hover:bg-[#3B82F6]/18'
                    : 'hover:bg-[#EBEEF4]/80 dark:hover:bg-[#1B202B]'
                }`}
              >
                <div
                  className={`h-5 w-5 rounded-md border flex items-center justify-center shrink-0 transition-colors ${
                    app.isInLibrary
                      ? 'border-[#2563EB] bg-[#2563EB] dark:border-[#3B82F6] dark:bg-[#3B82F6] text-white'
                      : 'border-[#B8C1D1] dark:border-[#3A4356] bg-transparent'
                  }`}
                >
                  {app.isInLibrary && <Check className="h-3.5 w-3.5 stroke-[3]" />}
                </div>

                <div className="h-11 w-14 rounded-lg overflow-hidden shrink-0">
                  <GameCover app={app} className="h-full w-full" />
                </div>

                <div className="flex-1 min-w-0">
                  <div className="flex items-baseline gap-2">
                    <span className="font-medium text-sm truncate">{app.label}</span>
                    <span className="text-[11px] text-[#5A6475] dark:text-[#929BAC] shrink-0">
                      {app.category}
                    </span>
                  </div>
                  <div className="text-xs font-mono text-[#5A6475] dark:text-[#929BAC] truncate">
                    {app.packageName}
                  </div>
                </div>
              </button>
            ))
          )}
        </div>

        <div className="px-6 py-4 border-t border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9]/60 dark:bg-[#0B0D11]/60 flex items-center justify-between gap-3 shrink-0">
          <span className="text-xs text-[#5A6475] dark:text-[#929BAC]">
            Selección guardada localmente
          </span>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[42px] px-5 py-2 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-sm font-semibold hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] transition-colors"
          >
            Listo
          </button>
        </div>
      </div>
    </div>
  );
}
