let businessTimeZone = 'Asia/Bishkek';
export function setBusinessTimeZone(zone) {
  new Intl.DateTimeFormat('en', { timeZone: zone }).format(new Date());
  businessTimeZone = zone;
}

export function money(value) {
  return new Intl.NumberFormat("ru-RU").format(Number(value || 0)) + " сом";
}

export function moneyOrDash(value) {
  return value === null || value === undefined ? "—" : money(value);
}

export function percent(value) {
  const normalized = Number(value || 0);
  return new Intl.NumberFormat("ru-RU", { maximumFractionDigits: 2 }).format(normalized) + "%";
}

export function stockMl(value) {
  return `${new Intl.NumberFormat("ru-RU").format(Number(value || 0))} мл`;
}

export function pieces(value) {
  return `${new Intl.NumberFormat("ru-RU").format(Number(value || 0))} шт`;
}

export function shiftDisplay(shift) {
  if (!shift) return "Смена";
  return `Смена №${shift.dailyShiftNumber || shift.id}`;
}

export function formatDateTime(value) {
  if (!value) return "—";
  try {
    return new Intl.DateTimeFormat("ru-RU", { timeZone: businessTimeZone,
      day: "2-digit",
      month: "short",
      hour: "2-digit",
      minute: "2-digit"
    }).format(new Date(value));
  } catch {
    return "—";
  }
}

export function formatAuditDate(value) {
  if (!value) return "—";
  try {
    return new Intl.DateTimeFormat("ru-RU", { timeZone: businessTimeZone,
      day: "2-digit",
      month: "2-digit",
      year: "2-digit"
    }).format(new Date(value));
  } catch {
    return "—";
  }
}

export function formatTime(value) {
  if (!value) return "—";
  try {
    return new Intl.DateTimeFormat("ru-RU", { timeZone: businessTimeZone, hour: "2-digit", minute: "2-digit" }).format(new Date(value));
  } catch {
    return "—";
  }
}

export function formatDate(value = new Date()) {
  if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)) return value;
  const parts = new Intl.DateTimeFormat('en', { timeZone: businessTimeZone, year: 'numeric', month: '2-digit', day: '2-digit' }).formatToParts(new Date(value));
  const part = type => parts.find(p => p.type === type).value;
  return `${part('year')}-${part('month')}-${part('day')}`;
}
export function addDays(date, days) {
  const next = new Date(`${formatDate(date)}T12:00:00Z`);
  next.setUTCDate(next.getUTCDate() + days);
  return next.toISOString().slice(0, 10);
}
export function calendarRange(type, date) {
  const base = new Date(`${date}T12:00:00Z`);
  let from = new Date(base), to = new Date(base);
  if (type === 'week') {
    from.setUTCDate(base.getUTCDate() - (base.getUTCDay() + 6) % 7);
    to = new Date(from); to.setUTCDate(from.getUTCDate() + 6);
  } else if (['month', 'quarter', 'year'].includes(type)) {
    const month = type === 'year' ? 0 : type === 'quarter' ? Math.floor(base.getUTCMonth()/3)*3 : base.getUTCMonth();
    from = new Date(Date.UTC(base.getUTCFullYear(), month, 1));
    to = new Date(Date.UTC(base.getUTCFullYear(), month + (type === 'year' ? 12 : type === 'quarter' ? 3 : 1), 0));
  }
  return { from: from.toISOString().slice(0,10), to: to.toISOString().slice(0,10) };
}

export function initials(name = "") {
  return name
    .split(" ")
    .filter(Boolean)
    .map((part) => part[0])
    .slice(0, 2)
    .join("") || "BP";
}

export function escapeHtml(value = "") {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}
