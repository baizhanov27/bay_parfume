import test from 'node:test';
import assert from 'node:assert/strict';
import { itemMaxVolume } from '../src/features/inventory/catalog.js';
import { mixtureText } from '../src/features/sales/cart-item.js';
import { stockAdjustment } from '../src/features/inventory/adjustment.js';

test('50 ml oil supplies 83 whole ml of finished perfume', () => {
  assert.equal(itemMaxVolume({ kind: 'PERFUME', stock: 50 }), 83);
  assert.equal(itemMaxVolume({ kind: 'PERFUME', stock: 0.6 }), 1);
  assert.equal(itemMaxVolume({ kind: 'PERFUME', stock: 0.59 }), 0);
  assert.equal(itemMaxVolume({ kind: 'PERFUME', stock: 50, maxSaleVolumeMl: 10 }), 10);
  assert.equal(itemMaxVolume({ kind: 'BOTTLE', stock: 50 }), 50);
});

test('recipe follows entered volume and preserves historical component values', () => {
  assert.equal(mixtureText(10), 'Масло: 6 мл · Парфюмерная вода: 4 мл');
  assert.equal(mixtureText(1), 'Масло: 0,6 мл · Парфюмерная вода: 0,4 мл');
  assert.equal(mixtureText(10, 7, 3), 'Масло: 7 мл · Парфюмерная вода: 3 мл');
});

test('oil inventory accepts hundredths; bottle inventory requires whole pieces', () => {
  assert.equal(stockAdjustment('INVENTORY', '1.4', 7, undefined, true).quantity, 1.4);
  assert.equal(stockAdjustment('RECEIPT', '0.01', 7, undefined, true).quantity, 0.01);
  assert.throws(() => stockAdjustment('INVENTORY', '1.4', 7));
  assert.throws(() => stockAdjustment('RECEIPT', '0.001', 7, undefined, true));
});
