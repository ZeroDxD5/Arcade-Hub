import { useState } from 'react';
import { CheckCircle2, Download, RefreshCw, ShieldCheck } from 'lucide-react';
import { SimulatedReleaseResponse, UpdaterConfig } from '../types/arcade';
import { buildGitHubReleaseHeaders, isNewerVersion, stripVersionPrefix } from '../utils/semver';

interface UpdaterViewProps {
  config: UpdaterConfig;
  onUpdateConfig: (next: UpdaterConfig) => void;
  onNotify: (msg: string) => void;
}

const SAMPLE_RELEASE: SimulatedReleaseResponse = {
  tag_name: 'v1.2.0',
  name: 'Arcade Hub 1.2.0',
  published_at: '2026-12-28T18:00:00Z',
  body: 'Mejoras en la detección de juegos con PackageManager, nuevo carrusel táctil y optimización del exportador PDF.',
  assets: [
    {
      name: 'arcade-hub-v1.2.0.apk',
      size: 18_420_000,
      browser_download_url:
        'https://github.com/TU_USUARIO/TU_REPO/releases/download/v1.2.0/arcade-hub-v1.2.0.apk',
    },
  ],
};

export function UpdaterView({ config, onUpdateConfig, onNotify }: UpdaterViewProps) {
  const [simulatedTag, setSimulatedTag] = useState(SAMPLE_RELEASE.tag_name);
  const [checkResult, setCheckResult] = useState<{
    checkedAt: string;
    source: 'Simulación local' | 'GitHub Releases';
    tagName: string;
    title: string;
    notes: string;
    downloadUrl: string;
    sizeMb: string;
    hasUpdate: boolean;
  } | null>(null);
  const [isChecking, setIsChecking] = useState(false);

  const headers = buildGitHubReleaseHeaders(config.updateToken);
  const hasToken = config.updateToken.trim().length > 0;

  const runSimulationCheck = () => {
    setIsChecking(true);
    window.setTimeout(() => {
      const hasUpdate = isNewerVersion(simulatedTag, config.appVersionName);
      setCheckResult({
        checkedAt: new Date().toLocaleTimeString('es-AR', { hour: '2-digit', minute: '2-digit' }),
        source: 'Simulación local',
        tagName: simulatedTag,
        title: `Arcade Hub ${stripVersionPrefix(simulatedTag)}`,
        notes: SAMPLE_RELEASE.body,
        downloadUrl: SAMPLE_RELEASE.assets[0].browser_download_url.replace(
          /v1\.2\.0/g,
          simulatedTag
        ),
        sizeMb: (SAMPLE_RELEASE.assets[0].size / 1_000_000).toFixed(1),
        hasUpdate,
      });
      setIsChecking(false);
    }, 320);
  };

  const runRealFetch = async () => {
    setIsChecking(true);
    try {
      const res = await fetch(config.releaseUrl, { headers });
      if (!res.ok) {
        onNotify(`GitHub Releases respondió HTTP ${res.status}.`);
        setIsChecking(false);
        return;
      }
      const json = (await res.json()) as SimulatedReleaseResponse;
      const tag = json.tag_name ?? '';
      const asset = json.assets?.[0];
      setCheckResult({
        checkedAt: new Date().toLocaleTimeString('es-AR', { hour: '2-digit', minute: '2-digit' }),
        source: 'GitHub Releases',
        tagName: tag,
        title: json.name || tag,
        notes: json.body || 'Sin notas de versión.',
        downloadUrl: asset?.browser_download_url ?? '',
        sizeMb: asset ? (asset.size / 1_000_000).toFixed(1) : '—',
        hasUpdate: isNewerVersion(tag, config.appVersionName),
      });
      onNotify(`Consulta completada: ${tag || 'sin tag'}`);
    } catch {
      onNotify('No se pudo conectar con la URL indicada (verificá el repositorio o usá la simulación).');
    } finally {
      setIsChecking(false);
    }
  };

  return (
    <section className="space-y-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl sm:text-4xl font-bold tracking-tight text-balance">
            Auto-actualizador interno
          </h1>
          <p className="text-sm text-[#5A6475] dark:text-[#929BAC] mt-1.5">
            Misma lógica exacta de <span className="font-mono">AppUpdater.kt</span> y{' '}
            <span className="font-mono">BuildConfig</span> para actualizaciones firmadas encima sin desinstalar.
          </p>
        </div>
        <div className="flex items-center gap-2.5">
          <button
            type="button"
            onClick={runSimulationCheck}
            disabled={isChecking}
            className="inline-flex items-center gap-2 min-h-[42px] px-4 py-2 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] text-sm font-medium hover:bg-[#EBEEF4] dark:hover:bg-[#1B202B] transition-colors whitespace-nowrap shrink-0"
          >
            <RefreshCw className={`h-4 w-4 ${isChecking ? 'animate-spin' : ''}`} />
            Probar comparación
          </button>
          <button
            type="button"
            onClick={runRealFetch}
            disabled={isChecking}
            className="inline-flex items-center gap-2 min-h-[42px] px-4 py-2 rounded-xl bg-[#2563EB] dark:bg-[#3B82F6] text-white text-sm font-medium hover:bg-[#1D4ED8] dark:hover:bg-[#2563EB] transition-colors whitespace-nowrap shrink-0"
          >
            <Download className="h-4 w-4" />
            Consultar GitHub
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <div className="lg:col-span-7 rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] p-6 space-y-5">
          <h2 className="font-display text-lg font-bold tracking-tight">
            Variables de <span className="font-mono text-base">build.gradle.kts</span>
          </h2>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-[#5A6475] dark:text-[#929BAC] mb-1.5">
                APP_VERSION_NAME
              </label>
              <input
                type="text"
                value={config.appVersionName}
                onChange={(e) => onUpdateConfig({ ...config, appVersionName: e.target.value })}
                className="w-full h-11 px-3.5 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9] dark:bg-[#0B0D11] text-sm font-mono tabular-nums focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#5A6475] dark:text-[#929BAC] mb-1.5">
                APP_VERSION_CODE
              </label>
              <input
                type="number"
                min={1}
                value={config.appVersionCode}
                onChange={(e) =>
                  onUpdateConfig({
                    ...config,
                    appVersionCode: Math.max(1, parseInt(e.target.value || '1', 10)),
                  })
                }
                className="w-full h-11 px-3.5 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9] dark:bg-[#0B0D11] text-sm font-mono tabular-nums focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-[#5A6475] dark:text-[#929BAC] mb-1.5">
              APP_RELEASE_URL
            </label>
            <input
              type="url"
              value={config.releaseUrl}
              onChange={(e) => onUpdateConfig({ ...config, releaseUrl: e.target.value })}
              className="w-full h-11 px-3.5 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9] dark:bg-[#0B0D11] text-xs font-mono focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-[#5A6475] dark:text-[#929BAC] mb-1.5">
                APP_UPDATE_TOKEN (vacío en repos públicos)
              </label>
              <input
                type="password"
                value={config.updateToken}
                onChange={(e) => onUpdateConfig({ ...config, updateToken: e.target.value })}
                placeholder="Dejar vacío para omitir header Authorization"
                className="w-full h-11 px-3.5 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9] dark:bg-[#0B0D11] text-sm font-mono focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#5A6475] dark:text-[#929BAC] mb-1.5">
                tag_name remoto de prueba
              </label>
              <input
                type="text"
                value={simulatedTag}
                onChange={(e) => setSimulatedTag(e.target.value)}
                placeholder="v1.2.0"
                className="w-full h-11 px-3.5 rounded-xl border border-[#DCE1EB] dark:border-[#252C3B] bg-[#F4F6F9] dark:bg-[#0B0D11] text-sm font-mono focus:outline-none focus:ring-2 focus:ring-[#2563EB]/40"
              />
            </div>
          </div>
        </div>

        <div className="lg:col-span-5 space-y-6">
          <div className="rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] p-6 space-y-4">
            <div className="flex items-center gap-2">
              <ShieldCheck className="h-5 w-5 text-[#2563EB] dark:text-[#60A5FA]" />
              <h2 className="font-display text-lg font-bold tracking-tight">Cabeceras HTTP activas</h2>
            </div>

            <pre className="rounded-xl bg-[#0B0D11] text-[#E2E8F0] p-4 text-xs font-mono leading-relaxed overflow-x-auto">
              {Object.entries(headers)
                .map(([key, value]) => `${key}: ${value}`)
                .join('\n')}
            </pre>

            <p className="text-xs text-[#5A6475] dark:text-[#929BAC] leading-relaxed">
              {hasToken
                ? 'Token configurado: se incluye Authorization: Bearer.'
                : 'Token vacío: la cabecera Authorization se omite por completo para evitar fallos en repos públicos.'}
            </p>
          </div>

          {checkResult && (
            <div className="rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] p-6 space-y-3">
              <div className="flex items-center justify-between gap-2 text-xs text-[#5A6475] dark:text-[#929BAC]">
                <span>{checkResult.source}</span>
                <span className="font-mono tabular-nums">{checkResult.checkedAt}</span>
              </div>
              <div className="flex items-center gap-2">
                <CheckCircle2 className="h-5 w-5 text-[#2563EB] dark:text-[#60A5FA]" />
                <h3 className="font-display text-lg font-bold">
                  {checkResult.hasUpdate
                    ? `Actualización disponible: ${checkResult.tagName}`
                    : 'Ya estás en la última versión'}
                </h3>
              </div>
              <p className="text-xs font-mono tabular-nums text-[#5A6475] dark:text-[#929BAC]">
                Remota ({stripVersionPrefix(checkResult.tagName)}) vs Local ({stripVersionPrefix(config.appVersionName)}) · APK {checkResult.sizeMb} MB
              </p>
              <p className="text-sm text-[#424C5E] dark:text-[#B6BECC] leading-relaxed">
                {checkResult.notes}
              </p>
              {checkResult.downloadUrl && (
                <div className="pt-1 text-xs font-mono text-[#5A6475] dark:text-[#929BAC] break-all">
                  assets[0].browser_download_url: {checkResult.downloadUrl}
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      <div className="rounded-2xl border border-[#DCE1EB] dark:border-[#252C3B] bg-white dark:bg-[#141820] p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h3 className="font-display text-base font-bold">
            Firma compartida con <span className="font-mono">app/debug.keystore</span>
          </h3>
          <p className="text-sm text-[#5A6475] dark:text-[#929BAC] mt-1">
            Tanto <span className="font-mono">debug</span> como <span className="font-mono">release</span> usan la misma clave local para instalar actualizaciones encima mediante <span className="font-mono">FileProvider</span> sin perder los datos de DataStore.
          </p>
        </div>
      </div>
    </section>
  );
}
