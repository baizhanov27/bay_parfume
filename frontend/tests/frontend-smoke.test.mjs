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

test('mixed payment requires matching cash and non-cash amounts before checkout', () => {
  assert.match(appSource, /id="mixed-payment-form"/);
  assert.match(appSource, /name="cashAmount"/);
  assert.match(appSource, /name="nonCashAmount"/);
  assert.match(appSource, /Math\.round\(\(cashAmount \+ nonCashAmount\) \* 100\)/);
  assert.match(appSource, /submitSale\(\{ cashAmount, nonCashAmount \}\)/);
});

test('registration notifications are independent, dismissible and persistent', () => {
  assert.match(appSource, /const allRequestsPromise = apiClient\.get\("\/admin\/registrations"\)/);
  assert.match(appSource, /data-action="dismiss-notification"/);
  assert.match(appSource, /data-action="clear-notifications"/);
  assert.match(appSource, /bay-dismissed-registration-notifications/);
});

test('responsive navigation and sales UX include direct pages, mobile date and profile search', () => {
  assert.match(appSource, /data-action="page-go"/);
  assert.match(appSource, /paginationPageTokens/);
  assert.match(appSource, /mobile-date-chip/);
  assert.match(appSource, /profile-sales-search/);
  assert.match(appSource, /cart-item-type/);
});

test('period dynamics are rendered as an accessible SVG chart', () => {
  assert.match(appSource, /function renderDailyDynamicsChart/);
  assert.match(appSource, /class="daily-chart"/);
  assert.match(appSource, /role="img"/);
});
