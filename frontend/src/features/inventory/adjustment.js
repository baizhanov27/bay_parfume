export function stockAdjustment(operation, rawQuantity, version, reason, fractional = false) {
  const quantity = Number(rawQuantity);
  if (String(rawQuantity).trim() === "" || !(fractional ? Number.isFinite(quantity) && Math.abs(quantity * 100 - Math.round(quantity * 100)) < 1e-7 : Number.isSafeInteger(quantity)) || quantity < 0
      || quantity > 2147483647 || (operation !== "INVENTORY" && quantity === 0)) {
    throw new Error("Укажите допустимое количество");
  }
  if (!["RECEIPT", "INCOME", "WRITE_OFF", "INVENTORY"].includes(operation)) throw new Error("Неизвестная операция");
  if (operation === "INVENTORY" && (!Number.isSafeInteger(version) || version < 0)) throw new Error("Обновите данные товара");
  return { operation, quantity, ...(operation === "INVENTORY" ? { expectedVersion: version } : {}), ...(reason ? { reason } : {}) };
}
