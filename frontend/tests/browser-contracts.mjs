// Run after vite build. PLAYWRIGHT_MODULE may point to an installed Playwright package.
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import { createServer } from 'node:http';
import { readFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const require = createRequire(import.meta.url);
const { chromium } = require(process.env.PLAYWRIGHT_MODULE || 'playwright');
const root = path.resolve(fileURLToPath(new URL('../dist/', import.meta.url)));
const nginx = await readFile(new URL('../nginx.server.conf', import.meta.url),'utf8');
const csp = nginx.match(/Content-Security-Policy "([^"\n]+)"/)[1];
const server = createServer(async (req,res) => {
  const requested = path.resolve(root, '.' + new URL(req.url,'http://localhost').pathname);
  if (!requested.startsWith(root)) { res.writeHead(403);res.end();return; }
  const file = path.extname(requested) ? requested : path.join(root,'index.html');
  try { const data=await readFile(file);res.writeHead(200,{'Content-Type':file.endsWith('.js')?'text/javascript':file.endsWith('.css')?'text/css':'text/html','Content-Security-Policy':csp});res.end(data); }
  catch {res.writeHead(404);res.end();}
});
await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve));
const base=`http://127.0.0.1:${server.address().port}`;
const browser=await chromium.launch({channel:process.env.BROWSER_CHANNEL || 'msedge',headless:true});
const attack='<img src=x onerror="globalThis.auditXss=1">';
const user={id:1,fullName:attack,role:'ADMIN'};
const sale={id:1,traderId:1,traderFullName:attack,shiftId:5,shiftDailyNumber:1,paymentMethod:'CASH',totalAmount:123,grossAmount:123,cashAmount:123,nonCashAmount:0,createdAt:'2026-09-24T19:00:00Z',items:[]};
async function setup(role='ADMIN') {
  const context=await browser.newContext({timezoneId:'America/Los_Angeles'});
  await context.addInitScript(({user})=>{
    if(!localStorage.getItem('bay_access_token')) {
      localStorage.setItem('bay_access_token','old-access');localStorage.setItem('bay_refresh_token','old-refresh');
      localStorage.setItem('bay_auth_user',JSON.stringify(user));localStorage.setItem('bay_auth_session','browser-session');
    }
  },{user:{...user,role}});
  let rotations=0;
  await context.route('**/api/**',async route=>{
    const req=route.request(),url=new URL(req.url()),endpoint=url.pathname;
    let data=[],status=200;
    if(endpoint==='/api/auth/refresh') {
      rotations++; await new Promise(resolve=>setTimeout(resolve,80));
      data={accessToken:'new-access',refreshToken:'new-refresh',userId:1,fullName:attack,role};
    } else if(endpoint==='/api/auth/me') {
      if(req.headers().authorization!=='Bearer new-access') status=401;
      data={...user,role};
    } else if(endpoint==='/api/settings/sales') data={maxSaleDiscountPercent:20,businessTimeZone:'Asia/Bishkek'};
    else if(endpoint==='/api/cash-shifts/current') data={id:5,status:'OPEN',dailyShiftNumber:1,openingCash:0,openedAt:'2026-09-24T18:00:00Z'};
    else if(endpoint.startsWith('/api/workspace/')) {
      const rows=endpoint.endsWith('/sales')?(role==='TRADER'||url.searchParams.get('mine')==='true'?[sale]:[sale,{...sale,id:2,traderId:2,totalAmount:999}]):[];
      const size=Number(url.searchParams.get('size')||20), index=Number(url.searchParams.get('page')||0);
      data={items:rows.slice(index*size,(index+1)*size),total:rows.length,page:index,size,totals:{revenue:rows.reduce((n,s)=>n+s.totalAmount,0),salesCount:rows.length,soldItems:0,soldBottles:0}};
    }
    else if(endpoint==='/api/cash-shifts/5/balance') data={shiftId:5,openingAmount:0,sales:475,expenses:1000,balance:-525};
    else if(endpoint==='/api/sales') data=role==='TRADER'?[sale]:[sale,{...sale,id:2,traderId:2,totalAmount:999}];
    else if(endpoint==='/api/sales/1') data=sale;
    else if(endpoint==='/api/reports/period') {status=503;data={message:'Period unavailable'};}
    else if(endpoint.startsWith('/api/reports/cash-shifts/')) data={shiftId:5,revenue:123,cashSales:123,salesCount:1};
    await route.fulfill({status,contentType:'application/json',body:JSON.stringify(status===200?{success:true,data}:data)});
  });
  return {context,rotations:()=>rotations};
}
try {
  const fixture=await setup();const page=await fixture.context.newPage();const errors=[];page.on('pageerror',e=>errors.push(e.message));
  await page.goto(base);await page.locator('[data-page="profile"]').first().click();
  await page.locator('[data-action="sale-detail"]').first().waitFor();
  assert.equal(await page.locator('[data-action="sale-detail"]').count(),1,'same name must not include another seller');
  await page.locator('[data-action="sale-detail"]').first().click();
  await page.getByText(attack,{exact:true}).last().waitFor();
  assert.equal(await page.locator('img[src="x"]').count(),0);assert.equal(await page.evaluate(()=>globalThis.auditXss),undefined);
  assert.equal(await page.evaluate(()=>localStorage.getItem('bay_access_token')),'new-access');
  await page.locator('[data-action="close-modal"]').first().click();
  await page.locator('[data-page="reports"]').first().click();
  await page.getByText('Period unavailable',{exact:true}).waitFor();
  assert.equal(await page.locator('.dashboard-grid .metric-card').count(),0,'failed period must not render numeric totals');
  assert.deepEqual(errors,[]);await fixture.context.close();
  console.log('PASS production CSP: expired auth/me, text-only sale detail, seller identity, failed report state');

  const tabs=await setup('TRADER');const first=await tabs.context.newPage(),second=await tabs.context.newPage();
  await Promise.all([first.goto(base),second.goto(base)]);
  await Promise.all([first.locator('.shift-copy').waitFor(),second.locator('.shift-copy').waitFor()]);
  await Promise.all([first.waitForFunction(()=>localStorage.getItem('bay_access_token')==='new-access'),second.waitForFunction(()=>localStorage.getItem('bay_access_token')==='new-access')]);
  await Promise.all([first.reload(),second.reload()]);
  await Promise.all([
    first.locator('.shift-copy strong').filter({hasText:'Кассовая смена открыта'}).waitFor(),
    second.locator('.shift-copy strong').filter({hasText:'Кассовая смена открыта'}).waitFor()
  ]);
  await first.setViewportSize({width:575,height:764});
  await first.locator('[data-action="toggle-shift"]').click();
  await first.locator('.shift-balance-total').waitFor();
  assert.equal(await first.locator('.shift-balance-total').innerText(),'-525 сом');
  assert.equal(await first.locator('#shift-form input[name="cash"]').inputValue(),'0');
  await first.locator('[data-action="close-modal"]').first().click();
  await first.setViewportSize({width:1280,height:900});
  const supportsWebLocks=await first.evaluate(()=>Boolean(navigator.locks?.request));
  if(supportsWebLocks) assert.equal(tabs.rotations(),1,'Web Locks must serialize two-tab refresh');
  else assert.ok(tabs.rotations()<=2,'without Web Locks each tab may rotate once');
  await first.locator('[data-page="profile"]').first().click();
  await first.locator('[data-action="sale-detail"]').first().waitFor();
  await second.locator('.shift-copy').filter({hasText:'123'}).waitFor();
  await first.locator('[data-action="logout"]').first().click();
  await second.locator('#login-form').waitFor();
  await tabs.context.close();console.log('PASS two-tab refresh and logout, trader shift total');
} finally {await browser.close();await new Promise(resolve=>server.close(resolve));}
