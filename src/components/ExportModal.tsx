import { useState } from 'react';
import { Download, MessageCircle, X } from 'lucide-react';
import { InstalledApp } from '../types/arcade';
import { exportCatalogToPdf } from '../utils/pdfExport';
import { buildWhatsAppUrl, formatArgentinaMobile } from '../utils/whatsapp';

interface ExportModalProps {
  isOpen: boolean;
  onClose: () => void;
  visibleApps: InstalledApp[];
  allGames: InstalledApp[];
  appVersion: string;
  onNotify: (message: string) => void;
}

export function ExportModal({
  isOpen,
  onClose,
  visibleApps,
  allGames,
  appVersion,
  onNotify,
}: ExportModalProps) {
  const [scope, setScope] = useState<'visible' | 'favorites' | 'all'>('visible');
  const [includeStats, setIncludeStats] = useState(true);
  const [includePackages, setIncludePackages] = useState(true);
  const [rawPhone, setRawPhone] = useState('');
  const [customNote, setCustomNote] = useState(
    'Te comparto mi catálogo de juegos y estadísticas desde Arcade Hub.'
  );

  if (!isOpen) return null;

  const targetApps =
    scope === 'visible'
      ? visibleApps
      : scope === 'favorites'
        ? allGames.filter((a) => a.isFavorite)
        : allGames;

  const formattedPhone = formatArgentinaMobile(rawPhone);
  const totalHours = (
    targetApps.reduce((sum, app) => sum + app.totalMinutesPlayed, 0) / 60
  ).toFixed(1);

  const summaryMessage = [
    customNote.trim(),
    `Títulos: ${targetApps.length} · Tiempo total: ${totalHours} h`,
    ...targetApps.slice(0, 6).map((a) => `- ${a.label} (${a.category}, ${a.launchCount} inicios)`),
  ].join('\n');

  const whatsAppHref = buildWhatsAppUrl(rawPhone, summaryMessage);

  const handleGeneratePdf = () => {
    if (targetApps.length === 0) {
      onNotify('No hay títulos en el filtro seleccionado para exportar.');
      return;
    }
    const filename = exportCatalogToPdf(targetApps, {
      title: 'Catálogo de Juegos — Arcade Hub',
      includeStats,
      includePackageNames: includePackages,
      appVersion,
    });
    onNotify(`PDF descargado: ${filename}`);
  };

  const handleCopyWhatsAppLink = async () => {
    try {
      await navigator.clipboard.writeText(whatsAppHref);
      onNotify(
        formattedPhone
          ? `Enlace copiado para WhatsApp ${formattedPhone}.`
          : 'Enlace de WhatsApp copiado al portapapeles.'
      );
    } catch {
      onNotify('No se pudo copiar el enlace.');
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="export-modal-title"
    >
      <div className="w-full max-w-lg rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-[#0F141E] dark:text-[#F2F4F8] shadow-2xl overflow-hidden">
        <div className="flex items-center justify-between px-6 py-4 border-b border-[#DCE1EB] dark:border-[#252C3B]">
          <div>
            <h2 id="export-modal-title" className="font-display text-lg font-bold tracking-tight">
              Exportar PDF y WhatsApp
            </h2>
            <p className="text-xs text-[#5A6475] dark:text-[#929BAC] mt-0.5">
              Generación local en el dispositivo con prefijo móvil de Argentina (549)
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Cerrar"
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-lg text-[#5A6475] dark:text-[#929BAC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="p-6 space-y-5">
          <div>
            <label className="block text-xs font-medium text-[#5A6475] dark:text-[#929BAC] mb-2">
              Alcance del catálogo
            </label>
            <div className="grid grid-cols-3 gap-1 p-1 rounded-xl bg-[#EBEEF4] dark:bg-[#0B0D11]">
              {(
                [
                  { id: 'visible', label: `Vista actual (${visibleApps.length})` },
                  { id: 'favorites', label: `Favoritos (${allGames.filter((a) => a.isFavorite).length})` },
                  { id: 'all', label: `Todos (${allGames.length})` },
                ] as const
              ).map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => setScope(opt.id)}
                  className={`py-2 px-2 rounded-lg text-xs font-medium whitespace-nowrap truncate transition-colors ${
                    scope === opt.id
                      ? 'bg-white dark:bg-[#1B202B] text-[#0F141E] dark:text-[#F2F4F8] shadow-sm'
                      : 'text-[#5A6475] dark:text-[#929BAC] hover:text-[#0F141E] dark:hover:text-[#F2F4F8]'
                  }`}
                >
                  {opt.label}
                </button>
              ))}
            </div>
          </div>

          <div className="flex flex-wrap gap-5">
            <label className="inline-flex items-center gap-2 text-sm cursor-pointer">
              <input
                type="checkbox"
                checked={includeStats}
                onChange={(e) => setIncludeStats(e.target.checked)}
                className="h-4 w-4 rounded accent-[#2563EB]"
              />
              Incluir resumen de horas e inicios
            </label>
            <label className="inline-flex items-center gap-2 text-sm cursor-pointer">
              <input
                type="checkbox"
                checked={includePackages}
                onChange={(e) => setIncludePackages(e.target.checked)}
                className="h-4 w-4 rounded accent-[#2563EB]"
              />
              Incluir nombre de paquete
            </label>
          </div>

          <div className="pt-4 border-t border-[#DCE1EB] dark:border-[#252C3B] space-y-3">
            <div>
              <label
                htmlFor="ar-phone-input"
                className="block text-xs font-medium text-[#5A6475] dark:text-[#929BAC] mb-1.5"
              >
                Número móvil de Argentina (opcional para chat directo)
              </label>
              <input
                id="ar-phone-input"
                type="tel"
                value={rawPhone}
                onChange={(e) => setRawPhone(e.target.value)}
                placeholder="Ej: 11 5555-1234 o 0351 15 444-8899"
                className="w-full h-11 px-3.5 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9] dark:bg-[#0B0D11] text-sm font-mono tabular-nums focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
              />
              <p className="mt-1.5 text-xs text-[#5A6475] dark:text-[#929BAC]">
                {formattedPhone ? (
                  <>
                    Formato WhatsApp normalizado:{' '}
                    <span className="font-mono font-medium tabular-nums text-[#2563EB] dark:text-[#60A5FA]">
                      {formattedPhone}
                    </span>
                  </>
                ) : (
                  'Quita automáticamente 0, 15, espacios y agrega prefijo 549.'
                )}
              </p>
            </div>

            <div>
              <label
                htmlFor="wa-note-input"
                className="block text-xs font-medium text-[#5A6475] dark:text-[#929BAC] mb-1.5"
              >
                Mensaje adjunto
              </label>
              <textarea
                id="wa-note-input"
                rows={2}
                value={customNote}
                onChange={(e) => setCustomNote(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9] dark:bg-[#0B0D11] text-sm resize-none focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
              />
            </div>
          </div>
        </div>

        <div className="px-6 py-4 border-t border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9]/60 dark:bg-[#0B0D11]/60 flex flex-wrap items-center justify-end gap-2.5">
          <button
            type="button"
            onClick={handleCopyWhatsAppLink}
            className="inline-flex items-center gap-2 min-h-[42px] px-4 py-2 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#1B202B] text-sm font-medium hover:bg-[#EBEEF4] dark:hover:bg-[#252C3B] transition-colors whitespace-nowrap shrink-0"
          >
            <MessageCircle className="h-4 w-4" />
            Copiar enlace wa.me
          </button>
          <a
            href={whatsAppHref}
            target="_blank"
            rel="noopener noreferrer"
            onClick={() =>
              onNotify(
                formattedPhone
                  ? `Abriendo WhatsApp hacia ${formattedPhone}`
                  : 'Abriendo selector de WhatsApp'
              )
            }
            className="inline-flex items-center gap-2 min-h-[42px] px-4 py-2 rounded-xl border border-[#2563EB]/30 bg-[#2563EB]/10 dark:bg-[#3B82F6]/15 text-[#2563EB] dark:text-[#93C5FD] text-sm font-medium hover:bg-[#2563EB]/15 transition-colors whitespace-nowrap shrink-0"
          >
            <MessageCircle className="h-4 w-4" />
            Abrir WhatsApp
          </a>
          <button
            type="button"
            onClick={handleGeneratePdf}
            className="inline-flex items-center gap-2 min-h-[42px] px-4 py-2 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-sm font-medium hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] transition-colors whitespace-nowrap shrink-0"
          >
            <Download className="h-4 w-4" />
            Descargar PDF
          </button>
        </div>
      </div>
    </div>
  );
}
