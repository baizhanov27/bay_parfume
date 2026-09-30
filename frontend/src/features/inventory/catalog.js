import { pieces, stockMl } from '../../shared/lib/formatters.js';

const palette = [
  ["#e5ddd5", "#b68b70", "#3c3430"],
  ["#e3e6dc", "#6f765c", "#424735"],
  ["#dde7e1", "#73917e", "#343b36"],
  ["#e6e0d5", "#8b7b5c", "#57513f"],
  ["#e9e3d7", "#d5c9aa", "#302c28"],
];

export function stockText(item) {
  return item?.kind === "BOTTLE" ? pieces(item.stock) : `${stockMl(item.stock)} масла`;
}

export function quantityUnit(item) {
  return item?.kind === "BOTTLE" ? "шт" : "мл";
}

export function unitPriceTitle(item) {
  return item?.kind === "BOTTLE" ? "за 1 шт" : "за 1 мл смеси";
}

export function stockTagText(p) {
  if (Number(p.stock || 0) <= 0) return "Закончился";
  if (p.stock <= p.minStock) return `Мало · ${stockText(p)}`;
  return stockText(p);
}

export function stockTagClass(p) {
  if (Number(p.stock || 0) <= 0) return "empty";
  return p.stock <= p.minStock ? "low" : "";
}

export function clampVolumeMl(value, min, max) {
  const parsed = Number.parseInt(value, 10);
  const safeMax = Math.max(min, Number(max || 0));
  if (!Number.isFinite(parsed)) return min;
  return Math.min(Math.max(parsed, min), safeMax);
}

export function itemMaxVolume(item) {
  if (item?.kind === "BOTTLE") {
    return Math.min(5000, Math.max(0, Number(item.stock || 0)));
  }
  return Math.min(Math.floor(Math.round(Number(item.stock || 0) * 100) / 60), Number(item.maxSaleVolumeMl || 5000), 5000);
}

export function mapPerfume(p) {
  const colors = palette[Number(p.id || 0) % palette.length];
  return {
    kind: "PERFUME",
    key: `PERFUME:${p.id}`,
    id: p.id,
    brand: p.brand,
    name: p.name,
    volumeMl: p.volumeMl,
    price: Number(p.salePrice || 0),
    cost: Number(p.purchasePrice || 0),
    stock: Number(p.stockQuantity || 0),
    version: p.version,
    minStock: Number(p.minStockQuantity || 0),
    maxSaleVolumeMl: Number(p.maxSaleVolumeMl || 5000),
    sku: p.sku,
    hasImage: p.hasImage,
    imageDataUrl: p.imageDataUrl || "",
    status: p.status,
    category: p.status === "ARCHIVED" ? "Архив" : "Склад",
    notes: "Карточка парфюма",
    bg: colors[0],
    bottle: colors[1],
    cap: colors[2]
  };
}

export function mapBottle(b) {
  const colors = palette[(Number(b.id || 0) + 5) % palette.length];
  return {
    kind: "BOTTLE",
    key: `BOTTLE:${b.id}`,
    id: b.id,
    brand: "Флакончик",
    name: b.name,
    volumeMl: b.volumeMl,
    price: Number(b.salePrice || 0),
    cost: Number(b.purchasePrice || 0),
    stock: Number(b.stockQuantity || 0),
    version: b.version,
    minStock: Number(b.minStockQuantity || 0),
    maxSaleVolumeMl: Number(b.stockQuantity || 0),
    sku: b.sku,
    hasImage: b.hasImage,
    imageDataUrl: b.imageDataUrl || "",
    status: b.status,
    category: b.status === "ARCHIVED" ? "Архив" : "Склад",
    notes: "Карточка флакончика",
    bg: colors[0],
    bottle: colors[1],
    cap: colors[2]
  };
}
