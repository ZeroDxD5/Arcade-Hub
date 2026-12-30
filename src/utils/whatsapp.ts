/**
 * Normaliza un número móvil de Argentina al formato internacional de WhatsApp: `549` + código de área + número.
 * Réplica exacta de `WhatsAppShareHelper.formatArgentinaMobile` en Kotlin.
 */
export function formatArgentinaMobile(rawPhone: string): string {
  let digits = rawPhone.replace(/[^0-9]/g, '');
  if (!digits) return '';

  if (digits.startsWith('00')) {
    digits = digits.slice(2);
  }

  if (digits.startsWith('549')) {
    digits = digits.slice(3);
  } else if (digits.startsWith('54')) {
    digits = digits.slice(2);
  }

  if (digits.startsWith('0')) {
    digits = digits.slice(1);
  }

  if (digits.length >= 12) {
    if (digits.startsWith('1115')) {
      digits = '11' + digits.slice(4);
    } else if (digits.slice(3, 5) === '15') {
      digits = digits.slice(0, 3) + digits.slice(5);
    } else if (digits.length >= 13 && digits.slice(4, 6) === '15') {
      digits = digits.slice(0, 4) + digits.slice(6);
    }
  }

  return `549${digits}`;
}

export function buildWhatsAppUrl(rawPhone: string, message: string): string {
  const formatted = formatArgentinaMobile(rawPhone);
  const encoded = encodeURIComponent(message);
  if (!formatted) {
    return `https://wa.me/?text=${encoded}`;
  }
  return `https://wa.me/${formatted}?text=${encoded}`;
}
