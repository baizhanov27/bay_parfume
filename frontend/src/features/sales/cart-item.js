export function cartItemKey(item) {
  return item?.key || `${item?.kind || "PERFUME"}:${item?.id}`;
}

export function cartLineDomKey(item) {
  return cartItemKey(item).replace(/[^a-zA-Z0-9_-]/g, "-");
}

export function cartLineTotal(item) {
  return Number(item?.price || 0) * Number(item?.qty || 0);
}

export function normalizePayment(value) {
  const allowed = ["CASH", "CARD", "TRANSFER", "MIXED"];
  return allowed.includes(value) ? value : "CARD";
}
