import assert from 'node:assert/strict';
import test from 'node:test';
import { createCartModel } from '../src/features/sales/cart.js';
import { cartItemKey, cartLineTotal } from '../src/features/sales/cart-item.js';
import { mapBottle, mapPerfume, itemMaxVolume } from '../src/features/inventory/catalog.js';
import { escapeHtml, moneyOrDash, formatDateTime } from '../src/shared/lib/formatters.js';

test('cart caps discount and reads changed cart and settings without recreation', () => {
  const state = { cart: [{ price: 100, qty: 2 }], settings: { maxSaleDiscountPercent: 20 }, cartDiscountAmount: 90 };
  const cart = createCartModel(state);
  assert.equal(cart.cartGrossTotal(), 200);
  assert.equal(cart.cartDiscountAmount(), 40);
  assert.equal(cart.cartFinalTotal(), 160);
  state.settings.maxSaleDiscountPercent = 10;
  state.cart = [{ price: 50, qty: 1 }];
  assert.equal(cart.cartDiscountAmount(), 5);
  assert.equal(cart.cartFinalTotal(), 45);
  state.cart = [];
  assert.equal(cart.cartFinalTotal(), 0);
  assert.equal(cart.cartDiscountPercent(), 0);
});

test('negative discounts do not increase checkout total', () => {
  const cart = createCartModel({ cart: [{ price: 12.5, qty: 2 }], cartDiscountAmount: -10, settings: { maxSaleDiscountPercent: 20 } });
  assert.equal(cart.cartFinalTotal(), 25);
  assert.equal(cartLineTotal({ price: 12.5, qty: 2 }), 25);
});

test('catalog preserves stock units and separates equal ids of bottles and perfumes', () => {
  const perfume = mapPerfume({ id: 1, salePrice: '20.50', stockQuantity: '120', maxSaleVolumeMl: 50 });
  const bottle = mapBottle({ id: 1, salePrice: '10', stockQuantity: '7' });
  assert.equal(perfume.price, 20.5);
  assert.equal(itemMaxVolume(perfume), 50);
  assert.equal(itemMaxVolume(bottle), 7);
  assert.notEqual(cartItemKey(perfume), cartItemKey(bottle));
});

test('display helpers escape untrusted HTML and handle absent values', () => {
  assert.equal(escapeHtml('<img title="x" onload=\'y\'>&'), '&lt;img title=&quot;x&quot; onload=&#039;y&#039;&gt;&amp;');
  assert.equal(moneyOrDash(null), '—');
  assert.equal(formatDateTime('invalid-date'), '—');
});

test('checkout displays and submits totals rounded to currency precision', () => {
  const cart = createCartModel({ cart: [{ price: 1.01, qty: 1 }], cartDiscountAmount: 1, settings: { maxSaleDiscountPercent: 20 } });
  assert.equal(cart.cartDiscountAmount(), 0.20);
  assert.equal(cart.cartFinalTotal(), 0.81);
});
