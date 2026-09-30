import test from "node:test";
import assert from "node:assert/strict";
import { stockAdjustment } from "../src/features/inventory/adjustment.js";
import { mapPerfume, mapBottle } from "../src/features/inventory/catalog.js";
test("inventory submits absolute zero or target with server version", () => {
  assert.deepEqual(stockAdjustment("INVENTORY", "0", 7), { operation: "INVENTORY", quantity: 0, expectedVersion: 7 });
  assert.equal(stockAdjustment("INVENTORY", "90", 7).quantity, 90);
  assert.equal(mapPerfume({ version: 7 }).version, 7);
  assert.equal(mapBottle({ version: 8 }).version, 8);
});
test("receipt/writeoff reject zero, fractions, negative and overflow instead of clamping", () => {
  for (const input of ["", "0", "-1", "1.5", "2147483648", "NaN"]) assert.throws(() => stockAdjustment("RECEIPT", input, 7));
  assert.throws(() => stockAdjustment("INVENTORY", "90", undefined));
  assert.deepEqual(stockAdjustment("WRITE_OFF", "10", 7), { operation: "WRITE_OFF", quantity: 10 });
});
