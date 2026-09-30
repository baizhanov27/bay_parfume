// Evidence harness: executes current application functions with in-memory DOM/network stubs.
// No browser, real server, database or external network. Assertions describe existing defects.
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import vm from 'node:vm';
import { webcrypto } from 'node:crypto';
import * as formatters from '../../frontend/src/shared/lib/formatters.js';
import * as catalog from '../../frontend/src/features/inventory/catalog.js';
import * as cartItem from '../../frontend/src/features/sales/cart-item.js';
import { createCartModel } from '../../frontend/src/features/sales/cart.js';

let checks = 0;
function observed(message) { checks++; console.log(`OBSERVED: ${message}`); }
function storage() {
  const data = new Map();
  return { getItem: k => data.get(k) ?? null, setItem: (k,v) => data.set(k,String(v)), removeItem: k => data.delete(k) };
}
const apiSource = (await readFile(new URL('../../frontend/src/api/apiClient.js', import.meta.url), 'utf8'))
  .replace('import.meta.env.VITE_API_BASE_URL', 'undefined').replaceAll('export ', '');
function apiContext(fetch) {
  const context = vm.createContext({ localStorage: storage(), fetch });
  vm.runInContext(apiSource + '\nglobalThis.audit = {apiClient, authStorage};', context);
  context.audit.authStorage.save({ accessToken: 'expired', refreshToken: 'valid', userId: 1, role: 'ADMIN' });
  return context;
}
function response(status, payload) { return {status, ok: status < 400, text: async () => JSON.stringify(payload)}; }
{
  const paths = [];
  const c = apiContext(async url => { paths.push(url); return response(401, {}); });
  await assert.rejects(c.audit.apiClient.get('/auth/me'));
  assert.deepEqual(paths, ['/api/auth/me']);
  assert.equal(c.audit.authStorage.getRefreshToken(), null);
  observed('/auth/me 401 clears a valid refresh token without trying refresh');
}
{
  const pendingRefresh = [];
  const c = apiContext(async (url, options) => {
    if (url === '/api/auth/refresh') return new Promise(resolve => pendingRefresh.push(resolve));
    return options.headers.Authorization === 'Bearer new-access' ? response(200, {data: []}) : response(401, {});
  });
  const a = c.audit.apiClient.get('/sales');
  const b = c.audit.apiClient.get('/perfumes');
  const settled = Promise.allSettled([a,b]);
  await new Promise(resolve => setImmediate(resolve));
  assert.equal(pendingRefresh.length, 2);
  pendingRefresh[0](response(200, {data:{accessToken:'new-access', refreshToken:'new-refresh', userId:1, role:'ADMIN'}}));
  await a;
  pendingRefresh[1](response(401, {}));
  await settled;
  assert.equal(c.audit.authStorage.getToken(), null);
  observed('concurrent 401 responses issue two refresh calls; a late rejection clears the successful session');
}

const appSource = (await readFile(new URL('../../frontend/src/app/app.js', import.meta.url), 'utf8'))
  .replace(/^import .*;\r?\n/gm, '').replace(/render\(\);\s*loadWorkspace\(\);\s*$/, '');
function appContext(apiClient) {
  const c = vm.createContext({ ...formatters, ...catalog, ...cartItem, createCartModel,
    Date, Intl, URLSearchParams, crypto: webcrypto, icon: () => '', apiClient,
    authStorage: {getUser: () => ({id:1, role:'ADMIN'}), getToken: () => 'token'},
    document: {addEventListener: () => {}}, window: {location:{search:'',pathname:'/'}} });
  vm.runInContext(appSource + `
    render = () => {}; showToast = () => {}; closeModal = () => {};
    loadWorkspace = async () => {}; showModal = html => { globalThis.modalHtml = html; };
    globalThis.audit = {state, submitSale, renderCart, showSaleDetail, buildPerfumeRequestBody,
      renderReportAnalysis, renderProfile, renderCash, loadReport, cartFinalTotal};`, c);
  return c;
}
{
  const posts = [];
  const c = appContext({post: (...args) => new Promise(resolve => posts.push({args, resolve}))});
  c.audit.state.currentShift = {id:1,status:'OPEN'};
  c.audit.state.cart = [{id:1,kind:'PERFUME',qty:1,stock:100,price:100,maxSaleVolumeMl:5000}];
  c.audit.state.loading = true;
  const html = c.audit.renderCart(true);
  assert.ok(!html.match(/data-action="checkout"[^>]*disabled/));
  const a = c.audit.submitSale(); const b = c.audit.submitSale();
  assert.equal(posts.length, 2);
  assert.notEqual(posts[0].args[2].headers['Idempotency-Key'], posts[1].args[2].headers['Idempotency-Key']);
  for (const item of posts) item.resolve({totalAmount:100});
  await Promise.all([a,b]);
  observed('checkout stays enabled while loading; two submissions send different idempotency keys');
}
{
  const payload = '<img src=x onerror="globalThis.auditXss=1">';
  const c = appContext({get: async () => ({id:1,traderFullName:payload,items:[],paymentMethod:'CASH'})});
  await c.audit.showSaleDetail(1);
  assert.ok(c.modalHtml.includes('<strong>' + payload + '</strong>'));
  observed('sale detail places unescaped trader fullName into HTML (CSP execution not tested)');
}
{
  const c = appContext({});
  const product = {brand:'B',name:'N',volumeMl:1,sku:'S',cost:10,price:20,stock:100,minStock:0,maxSaleVolumeMl:5000};
  const body = c.audit.buildPerfumeRequestBody(product, 'data:image/png;base64,AA==');
  assert.equal(body.stockQuantity,100);
  observed('photo-only update resends cached absolute stockQuantity=100');
  c.audit.state.periodReport = null; c.audit.state.report = {salesCount:7,revenue:123456};
  const html = c.audit.renderReportAnalysis({from:'2026-09-01',to:'2026-09-25'});
  assert.ok(html.includes(formatters.money(123456)));
  observed('missing period report is displayed using daily totals under the period heading');
  c.audit.state.user = {id:1,role:'ADMIN',fullName:'Same Name'};
  c.audit.state.sales = [{id:2,traderId:2,traderFullName:'Same Name',totalAmount:100,items:[]}];
  assert.ok(c.audit.renderProfile().includes('data-id="2"'));
  observed('admin profile includes another user sale if full names match');
}
assert.equal(formatters.formatDate(new Date('2026-09-25T01:00:00+06:00')), '2026-09-24');
observed('frontend date filter assigns 01:00 Bishkek sale to previous UTC day');
assert.equal(catalog.itemMaxVolume({kind:'BOTTLE', stock:6000}), 6000);
observed('bottle UI allows 6000 while backend SaleItemRequest caps quantity at 5000');
console.log(`Audit probes reproduced: ${checks}`);
