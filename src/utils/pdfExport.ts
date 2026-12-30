import jsPDF from 'jspdf';
import autoTable from 'jspdf-autotable';
import { InstalledApp } from '../types/arcade';

export interface PdfExportOptions {
  title: string;
  includeStats: boolean;
  includePackageNames: boolean;
  appVersion: string;
}

export function exportCatalogToPdf(apps: InstalledApp[], options: PdfExportOptions): string {
  const doc = new jsPDF({ orientation: 'portrait', unit: 'pt', format: 'a4' });
  const now = new Date();
  const formattedDate = now.toLocaleString('es-AR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });

  const totalMinutes = apps.reduce((sum, app) => sum + app.totalMinutesPlayed, 0);
  const totalHours = (totalMinutes / 60).toFixed(1);
  const totalLaunches = apps.reduce((sum, app) => sum + app.launchCount, 0);
  const favCount = apps.filter((a) => a.isFavorite).length;

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(20);
  doc.setTextColor(15, 20, 30);
  doc.text(options.title, 40, 56);

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(10);
  doc.setTextColor(90, 100, 117);
  doc.text(
    `Arcade Hub v${options.appVersion}  ·  Generado el ${formattedDate}  ·  Modo 100% Offline-First`,
    40,
    76
  );

  if (options.includeStats) {
    doc.setDrawColor(220, 225, 235);
    doc.line(40, 92, 555, 92);

    doc.setFont('helvetica', 'bold');
    doc.setFontSize(11);
    doc.setTextColor(37, 99, 235);
    doc.text(`${apps.length}`, 40, 118);
    doc.text(`${favCount}`, 170, 118);
    doc.text(`${totalLaunches}`, 300, 118);
    doc.text(`${totalHours} h`, 430, 118);

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9);
    doc.setTextColor(90, 100, 117);
    doc.text('Títulos listados', 40, 132);
    doc.text('Favoritos', 170, 132);
    doc.text('Inicios totales', 300, 132);
    doc.text('Tiempo acumulado', 430, 132);
  }

  const head = [
    [
      'Título',
      'Categoría',
      ...(options.includePackageNames ? ['Paquete'] : []),
      'Versión',
      'Inicios',
      'Tiempo',
      'Fav.',
    ],
  ];

  const body = apps.map((app) => [
    app.label,
    app.category,
    ...(options.includePackageNames ? [app.packageName] : []),
    app.versionName,
    String(app.launchCount),
    `${(app.totalMinutesPlayed / 60).toFixed(1)} h`,
    app.isFavorite ? 'Sí' : '—',
  ]);

  autoTable(doc, {
    startY: options.includeStats ? 152 : 102,
    head,
    body,
    styles: {
      fontSize: 9,
      cellPadding: 7,
      textColor: [24, 30, 42],
      lineColor: [226, 231, 240],
      lineWidth: 0.5,
    },
    headStyles: {
      fillColor: [37, 99, 235],
      textColor: [255, 255, 255],
      fontStyle: 'bold',
    },
    alternateRowStyles: {
      fillColor: [246, 248, 252],
    },
    margin: { left: 40, right: 40 },
  });

  const filename = `arcade-hub-catalogo-${now.toISOString().slice(0, 10)}.pdf`;
  doc.save(filename);
  return filename;
}
