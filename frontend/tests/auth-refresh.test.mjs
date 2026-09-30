import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import vm from 'node:vm';

const source = (await fs.readFile(new URL('../src/api/apiClient.js', import.meta.url), 'utf8'))
  .replace('import.meta.env.VITE_API_BASE_URL', "'/api'")
  .replaceAll('export ', '') + '\nglobalThis.api = { apiClient, authStorage };';
const response = (status, data) => ({ status, ok: status < 400, text: async () => JSON.stringify(data) });
const auth = { accessToken: 'old-access', refreshToken: 'old-refresh', userId: 1, role: 'TRADER' };
const deferred = () => { let resolve; const promise = new Promise(r => { resolve = r; }); return { promise, resolve }; };
function client(fetch) {
  const values = new Map();
  const context = vm.createContext({ fetch, localStorage: {
    getItem: key => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, value),
    removeItem: key => values.delete(key)
  }});
  vm.runInContext(source, context);
  context.api.authStorage.save(auth);
  return context.api;
}

test('simultaneous 401 responses rotate once and both requests retry', async () => {
  let rotations = 0;
  const api = client(async (url, options) => {
    if (url.endsWith('/auth/refresh')) {
      rotations++;
      return response(200, { ...auth, accessToken: 'new-access', refreshToken: 'new-refresh' });
    }
    return options.headers.Authorization === 'Bearer old-access' ? response(401, {}) : response(200, 'ok');
  });
  assert.deepEqual(await Promise.all([api.apiClient.get('/one'), api.apiClient.get('/two')]), ['ok', 'ok']);
  assert.equal(rotations, 1);
  assert.equal(api.authStorage.getRefreshToken(), 'new-refresh');
});

test('logout during refresh cannot restore saved credentials', async () => {
  const started = deferred();
  const finish = deferred();
  const api = client(async url => {
    if (url.endsWith('/auth/refresh')) { started.resolve(); return finish.promise; }
    return response(401, {});
  });
  const pending = api.apiClient.get('/one');
  await started.promise;
  api.authStorage.clear();
  finish.resolve(response(200, { ...auth, accessToken: 'new-access', refreshToken: 'new-refresh' }));
  await assert.rejects(pending);
  assert.equal(api.authStorage.getToken(), null);
});

test('refresh 503 preserves credentials for a later retry', async () => {
  const api = client(async url => response(url.endsWith('/auth/refresh') ? 503 : 401, {}));
  await assert.rejects(api.apiClient.get('/one'), error => error.status === 503);
  assert.equal(api.authStorage.getRefreshToken(), 'old-refresh');
});

test('late 401 from previous login cannot clear the new login', async () => {
  const finish = deferred();
  const api = client(() => finish.promise);
  const pending = api.apiClient.get('/one');
  api.authStorage.save({ ...auth, accessToken: 'different-login', refreshToken: 'different-refresh' });
  finish.resolve(response(401, {}));
  await assert.rejects(pending);
  assert.equal(api.authStorage.getToken(), 'different-login');
});

test('ordinary forbidden response preserves login, unauthorized refresh clears it', async () => {
  const forbidden = client(async () => response(403, {}));
  await assert.rejects(forbidden.apiClient.get('/admin/test'), error => error.status === 403);
  assert.equal(forbidden.authStorage.getToken(), 'old-access');
  const unauthorized = client(async () => response(401, {}));
  await assert.rejects(unauthorized.apiClient.get('/one'), error => error.status === 401);
  assert.equal(unauthorized.authStorage.getToken(), null);
});

test('expired access on auth me refreshes and user update cannot restore old token', async () => {
  let refreshes=0;
  const api=client(async (url, options)=>{
    if(url.endsWith('/auth/refresh')) {refreshes++;return response(200,{...auth,accessToken:'new-access',refreshToken:'new-refresh'});}
    return options.headers.Authorization==='Bearer old-access'?response(401,{}):response(200,{id:1,fullName:'Current',role:'TRADER'});
  });
  const user=await api.apiClient.get('/auth/me');api.authStorage.saveUser(user);
  assert.equal(api.authStorage.getToken(),'new-access');assert.equal(refreshes,1);
});
test('successful stale response is discarded after logout or another login',async()=>{
  const finish=deferred(),api=client(()=>finish.promise);const pending=api.apiClient.get('/sales');
  api.authStorage.save({...auth,userId:2});finish.resolve(response(200,[{private:true}]));
  await assert.rejects(pending,error=>error.code==='STALE_SESSION');
});
test('invalid login does not consume refresh or clear current session',async()=>{
  let calls=0;const api=client(async()=>{calls++;return response(401,{});});
  await assert.rejects(api.apiClient.post('/auth/login',{}));assert.equal(calls,1);assert.equal(api.authStorage.getRefreshToken(),'old-refresh');
});

test('new login does not share an old in-flight refresh', async () => {
  const oldStarted=deferred(),oldFinish=deferred();
  const api=client(async(url,options)=>{
    if(url.endsWith('/auth/refresh')) {
      if(JSON.parse(options.body).refreshToken==='old-refresh') {oldStarted.resolve();return oldFinish.promise;}
      return response(200,{...auth,accessToken:'new-login-fresh',refreshToken:'new-login-rotated'});
    }
    return options.headers.Authorization==='Bearer new-login-fresh'?response(200,'ok'):response(401,{});
  });
  const old=api.apiClient.get('/old');const rejected=assert.rejects(old);
  await oldStarted.promise;
  api.authStorage.save({...auth,accessToken:'new-login-expired',refreshToken:'new-login-refresh'});
  assert.equal(await api.apiClient.get('/new'),'ok');
  oldFinish.resolve(response(401,{}));await rejected;
  assert.equal(api.authStorage.getToken(),'new-login-fresh');
});

test('rotation completed between 401 token check and refresh snapshot does not rotate the successor', async()=>{
  const values=new Map();let changed=false,rotations=0;
  const context=vm.createContext({localStorage:{
    getItem(key){if(key==='bay_refresh_token' && !changed){changed=true;values.set('bay_access_token','new-access');values.set('bay_refresh_token','new-refresh');}return values.get(key)??null;},
    setItem:(key,value)=>values.set(key,value),removeItem:key=>values.delete(key)
  },fetch:async(url,options)=>{if(url.endsWith('/auth/refresh')){rotations++;return response(200,auth);}return options.headers.Authorization==='Bearer new-access'?response(200,'ok'):response(401,{});}});
  vm.runInContext(source,context);context.api.authStorage.save(auth);
  assert.equal(await context.api.apiClient.get('/auth/me'),'ok');assert.equal(rotations,0);assert.equal(context.api.authStorage.getToken(),'new-access');
});
