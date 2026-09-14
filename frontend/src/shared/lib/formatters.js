export function money(value) {
  return new Intl.NumberFormat("ru-RU").format(Number(value || 0)) + " ⃀";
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
    return new Intl.DateTimeFormat("ru-RU", {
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
    return new Intl.DateTimeFormat("ru-RU", {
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
    return new Intl.DateTimeFormat("ru-RU", { hour: "2-digit", minute: "2-digit" }).format(new Date(value));
  } catch {
    return "—";
  }
}

export function formatDate(value) {
  if (!value) return new Date().toISOString().slice(0, 10);
  return value instanceof Date ? value.toISOString().slice(0, 10) : value;
}

export function addDays(date, days) {
  const next = new Date(date);
  next.setDate(next.getDate() + days);
  return next;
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
