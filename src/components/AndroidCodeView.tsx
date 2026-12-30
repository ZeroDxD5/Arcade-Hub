import { useState } from 'react';
import { Check, Copy, Download, FileCode2 } from 'lucide-react';
import { ANDROID_PROJECT_FILES, AndroidProjectFile } from '../data/androidProject';

interface AndroidCodeViewProps {
  onNotify: (msg: string) => void;
}

export function AndroidCodeView({ onNotify }: AndroidCodeViewProps) {
  const [selectedId, setSelectedId] = useState(ANDROID_PROJECT_FILES[0].id);
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const selectedFile: AndroidProjectFile =
    ANDROID_PROJECT_FILES.find((f) => f.id === selectedId) ?? ANDROID_PROJECT_FILES[0];

  const groups = Array.from(new Set(ANDROID_PROJECT_FILES.map((f) => f.group)));

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(selectedFile.content);
      setCopiedId(selectedFile.id);
      onNotify(`Copiado: ${selectedFile.path}`);
      window.setTimeout(() => setCopiedId(null), 1800);
    } catch {
      onNotify('No se pudo copiar al portapapeles.');
    }
  };

  const handleDownload = () => {
    const blob = new Blob([selectedFile.content], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = selectedFile.label;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
    onNotify(`Descargado: ${selectedFile.label}`);
  };

  return (
    <section className="space-y-6">
      <div>
        <h1 className="font-display text-3xl sm:text-4xl font-bold tracking-tight text-balance">
          Proyecto Android nativo
        </h1>
        <p className="text-sm text-[#5A6475] dark:text-[#929BAC] mt-1.5">
          Código Kotlin + Jetpack Compose + Gradle guardado en <span className="font-mono">/android</span> listo para abrir en Android Studio.
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <aside className="lg:col-span-4 rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] p-4 space-y-5">
          {groups.map((group) => (
            <div key={group}>
              <div className="px-2 pb-1.5 text-xs font-semibold text-[#5A6475] dark:text-[#929BAC]">
                {group}
              </div>
              <div className="space-y-0.5">
                {ANDROID_PROJECT_FILES.filter((f) => f.group === group).map((file) => {
                  const active = file.id === selectedFile.id;
                  return (
                    <button
                      key={file.id}
                      type="button"
                      onClick={() => setSelectedId(file.id)}
                      className={`w-full flex items-center gap-2.5 px-3 py-2 rounded-lg text-left text-xs font-mono transition-colors ${
                        active
                          ? 'bg-[#2563EB]/10 dark:bg-[#3B82F6]/15 text-[#2563EB] dark:text-[#93C5FD] font-semibold'
                          : 'text-[#424C5E] dark:text-[#B6BECC] hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B]'
                      }`}
                    >
                      <FileCode2 className="h-3.5 w-3.5 shrink-0 opacity-75" />
                      <span className="truncate">{file.label}</span>
                    </button>
                  );
                })}
              </div>
            </div>
          ))}
        </aside>

        <div className="lg:col-span-8 rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] overflow-hidden">
          <div className="px-5 py-4 border-b border-[#DCE1EB] dark:border-[#252C3B] flex flex-wrap items-center justify-between gap-3">
            <div className="min-w-0">
              <div className="font-mono text-sm font-semibold truncate">{selectedFile.path}</div>
              <p className="text-xs text-[#5A6475] dark:text-[#929BAC] mt-0.5">
                {selectedFile.summary}
              </p>
            </div>
            <div className="flex items-center gap-2 shrink-0">
              <button
                type="button"
                onClick={handleCopy}
                className="inline-flex items-center gap-1.5 min-h-[38px] px-3 py-1.5 rounded-lg border border-[#DCE1EB] dark:border-[#252C3B] text-xs font-medium hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors whitespace-nowrap"
              >
                {copiedId === selectedFile.id ? (
                  <Check className="h-3.5 w-3.5 text-[#10B981]" />
                ) : (
                  <Copy className="h-3.5 w-3.5" />
                )}
                {copiedId === selectedFile.id ? 'Copiado' : 'Copiar'}
              </button>
              <button
                type="button"
                onClick={handleDownload}
                className="inline-flex items-center gap-1.5 min-h-[38px] px-3 py-1.5 rounded-lg bg-[#2563EB] dark:bg-[#3B82F6] text-white text-xs font-medium hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] transition-colors whitespace-nowrap"
              >
                <Download className="h-3.5 w-3.5" />
                Descargar
              </button>
            </div>
          </div>

          <pre className="p-5 bg-[#0B0D11] text-[#E2E8F0] text-xs font-mono leading-relaxed overflow-auto max-h-[620px]">
            <code>{selectedFile.content}</code>
          </pre>
        </div>
      </div>
    </section>
  );
}
