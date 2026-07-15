import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';

const root = dirname(dirname(fileURLToPath(import.meta.url)));
const appSource = readFileSync(join(root, 'src/app/app.js'), 'utf8');
const apiSource = readFileSync(join(root, 'src/api/apiClient.js'), 'utf8');

test('frontend keeps ADMIN-only pages hidden from TRADER navigation', () => {
  assert.match(appSource, /const adminPages = \["admin", "reports", "workers", "expenses", "log", "settings"\]/);
  assert.match(appSource, /renderForbidden\("Админка доступна только ADMIN"\)/);
});

test('frontend has refresh-token aware auth storage and logout flow', () => {
  assert.match(apiSource, /const REFRESH_TOKEN_KEY = 'bay_refresh_token'/);
  assert.match(apiSource, /\/auth\/refresh/);
  assert.match(apiSource, /getRefreshToken/);
  assert.match(appSource, /apiClient\.post\("\/auth\/logout"/);
});

test('frontend clears auth state only on unauthorized, not on forbidden', () => {
  assert.match(apiSource, /if \(response\.status === 401\)/);
  assert.doesNotMatch(apiSource, /response\.status === 403[\s\S]*authStorage\.clear\(\)/);
});

test('frontend production bundle source does not contain console logging', () => {
  assert.doesNotMatch(appSource, /console\.(log|debug|error|warn)\(/);
  assert.doesNotMatch(apiSource, /console\.(log|debug|error|warn)\(/);
});


test('frontend has production admin UX for registration history and worker role changes', () => {
  assert.match(appSource, /registrationFilter: "PENDING"/);
  assert.match(appSource, /data-registration-filter/);
  assert.match(appSource, /showRejectRegistrationForm/);
  assert.match(appSource, /\/admin\/workers\/\$\{form\.dataset\.id\}\/role/);
});

test('sale requests use an idempotency key to prevent duplicate stock write-off', () => {
  assert.match(appSource, /crypto\.getRandomValues\(bytes\)/);
  assert.match(appSource, /"Idempotency-Key": idempotencyKey/);
  assert.match(apiSource, /post: \(path, body, options = \{\}\)/);
});
