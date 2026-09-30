import test from 'node:test';
import assert from 'node:assert/strict';
import { createCheckout } from '../src/features/sales/checkout.js';

function storage() {
  const values = new Map();
  return { getItem: key => values.get(key) ?? null, setItem: (key, value) => values.set(key, value), removeItem: key => values.delete(key) };
}
const payload = () => ({ shiftId: 7, paymentMethod: 'CARD', expectedTotal: 5000, items: [{ perfumeId: 3, quantity: 2 }] });
const error = (status, code) => Object.assign(new Error('request failed'), { status, code });

test('double click sends one request', async () => {
  let resolve;
  let calls = 0;
  const checkout = createCheckout({ storage: storage(), newKey: () => 'one-key', send: () => {
    calls++;
    return new Promise(done => { resolve = done; });
  }});
  const first = checkout.submit(1, payload());
  assert.equal(await checkout.submit(1, payload()), null);
  assert.equal(calls, 1);
  resolve({ id: 9 });
  assert.equal((await first).id, 9);
  assert.equal(checkout.pending(1), null);
});

test('lost response after commit and tab reload reuse original key and payload', async () => {
  const persisted = storage();
  const sales = new Map();
  let stock = 10;
  let loseResponse = true;
  const send = async (body, key) => {
    if (!sales.has(key)) { stock -= body.items[0].quantity; sales.set(key, { id: 9, body }); }
    if (loseResponse) { loseResponse = false; throw error(0); }
    return sales.get(key);
  };
  const first = createCheckout({ storage: persisted, newKey: () => 'original', send });
  await assert.rejects(first.submit(1, payload()));
  const afterReload = createCheckout({ storage: persisted, newKey: () => 'must-not-be-used', send });
  const changedCart = { ...payload(), expectedTotal: 9000, items: [{ perfumeId: 8, quantity: 5 }] };
  const result = await afterReload.submit(1, changedCart);
  assert.deepEqual(result.body, payload());
  assert.equal(sales.size, 1);
  assert.equal(stock, 8);
});

test('mutating the cart during a request cannot mutate the saved payload', async () => {
  const checkout = createCheckout({ storage: storage(), newKey: () => 'key', send: async () => { throw error(503); } });
  const cart = payload();
  const pending = checkout.submit(1, cart);
  cart.items[0].quantity = 99;
  await assert.rejects(pending);
  assert.equal(checkout.pending(1).payload.items[0].quantity, 2);
});

test('price conflict allows a new explicit confirmation with a new key', async () => {
  let keys = 0;
  let conflict = true;
  const checkout = createCheckout({ storage: storage(), newKey: () => String(++keys), send: async () => {
    if (conflict) throw error(409, 'SALE_PRICE_CHANGED');
    return { id: 9 };
  }});
  await assert.rejects(checkout.submit(1, payload()));
  assert.equal(checkout.pending(1), null);
  conflict = false;
  await checkout.submit(1, { ...payload(), expectedTotal: 6000 });
  assert.equal(keys, 2);
});

test('rate limit after an ambiguous response cannot discard the original attempt', async () => {
  let status = 0;
  const checkout = createCheckout({ storage: storage(), newKey: () => 'original', send: async () => { throw error(status); } });
  await assert.rejects(checkout.submit(1, payload()));
  status = 429;
  await assert.rejects(checkout.submit(1, payload()));
  assert.equal(checkout.pending(1).key, 'original');
});

test('pending checkout is scoped to its owner', async () => {
  const checkout = createCheckout({ storage: storage(), newKey: () => 'original', send: async () => { throw error(0); } });
  await assert.rejects(checkout.submit(1, payload()));
  assert.equal(checkout.pending(2), null);
  assert.equal(checkout.pending(1).owner, 1);
});

test('unavailable storage prevents sending an unrecoverable sale', async () => {
  let sent = false;
  const checkout = createCheckout({ storage: { getItem: () => null, setItem: () => { throw Error('quota'); } }, newKey: () => 'key', send: () => { sent = true; } });
  await assert.rejects(checkout.submit(1, payload()));
  assert.equal(sent, false);
});

test('checkout enforces API limit of 100 positions before persisting or sending', async () => {
  let calls=0;const checkout=createCheckout({storage:storage(),newKey:()=> 'key',send:async()=>{calls++;return {id:1};}});
  await assert.rejects(checkout.submit(1,{...payload(),items:Array.from({length:101},(_,i)=>({perfumeId:i+1,quantity:1}))}));
  assert.equal(calls,0);assert.equal(checkout.pending(1),null);
  await checkout.submit(1,{...payload(),items:Array.from({length:100},(_,i)=>({perfumeId:i+1,quantity:1}))});
  assert.equal(calls,1);
});
