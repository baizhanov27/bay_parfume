// Real Java/PostgreSQL/browser checkout. Uses an isolated schema and never reads application .env.
import assert from 'node:assert/strict';
import {spawn,execFileSync} from 'node:child_process';
import {randomBytes} from 'node:crypto';
import {createServer} from 'node:http';
import {readFile,readdir} from 'node:fs/promises';
import {createWriteStream} from 'node:fs';
import path from 'node:path';
import {chromium} from 'playwright';
const root=path.resolve(import.meta.dirname,'../..');
const schema='e2e_'+randomBytes(8).toString('hex');
const pgHost=process.env.TEST_PG_HOST||'127.0.0.1',pgPort=process.env.TEST_PG_PORT||'55439';
const psql=process.env.TEST_PSQL||(process.platform==='win32'?'C:/Program Files/PostgreSQL/18/bin/psql.exe':'psql');
const sql=command=>execFileSync(psql,['-h',pgHost,'-p',pgPort,'-U','postgres','-d','postgres','-v','ON_ERROR_STOP=1','-c',command],{windowsHide:true,env:process.env,stdio:'pipe'});
sql(`CREATE SCHEMA ${schema}`);
const password=randomBytes(20).toString('hex');
const jar=process.env.TEST_JAR || (await readdir(path.join(root,'target'))).find(name=>name==='bay-parfume-0.0.1-SNAPSHOT.jar');
assert.ok(jar,'Run Maven package first');
const api='http://127.0.0.1:18087';
const log=createWriteStream(path.join(root,'target/iteration-6-live-backend.log'));
const javaExecutable=process.env.TEST_JAVA || (process.env.JAVA_HOME ? path.join(process.env.JAVA_HOME,'bin',process.platform==='win32'?'java.exe':'java') : process.platform==='win32'?'C:/Program Files/Java/jdk-21/bin/java.exe':'java');
const java=spawn(javaExecutable,['-jar',path.join(root,'target',jar),'--spring.config.import=',`--spring.datasource.url=jdbc:postgresql://${pgHost}:${pgPort}/postgres?currentSchema=${schema}`,'--spring.datasource.username=postgres',`--spring.liquibase.default-schema=${schema}`,`--spring.jpa.properties.hibernate.default_schema=${schema}`,'--server.port=18087','--app.production-mode=false','--app.seed-test-data=false','--app.telegram.bot-token=','--app.telegram.admin-chat-ids=','--app.telegram.long-polling-enabled=false','--app.telegram.outbox-enabled=false','--app.initial-admin.email=browser@example.test','--app.initial-trader.email=','--app.initial-trader.password='],{cwd:root,windowsHide:true,env:{...process.env,JWT_SECRET:randomBytes(48).toString('hex'),INITIAL_ADMIN_PASSWORD:password,SPRING_DATASOURCE_PASSWORD:process.env.PGPASSWORD||''},stdio:['ignore','pipe','pipe']});
java.stdout.pipe(log);java.stderr.pipe(log);
let browser,server;
try {
  let ready=false;
  for(let i=0;i<120;i++){try{const health=await fetch(api+'/api/health',{signal:AbortSignal.timeout(5000)});await health.arrayBuffer();if(health.ok){ready=true;break;}}catch{}if(java.exitCode!==null)break;await new Promise(r=>setTimeout(r,500));}
  assert.ok(ready,'Backend did not become ready; inspect iteration-6-live-backend.log');
  let token;
  async function request(endpoint,method='GET',body){const response=await fetch(api+'/api'+endpoint,{method,headers:{'Content-Type':'application/json',...(token?{Authorization:`Bearer ${token}`}:{})},body:body===undefined?undefined:JSON.stringify(body)});assert.ok(response.ok,`${method} ${endpoint}: ${response.status} ${await (response.ok?Promise.resolve(''):response.text())}`);return (await response.json()).data;}
  const auth=await request('/auth/login','POST',{email:'browser@example.test',password});token=auth.accessToken;
  const user=await request('/auth/me');const shift=await request('/cash-shifts/open','POST',{openingCash:100});
  let product;
  for(let i=0;i<25;i++){const p=await request('/perfumes','POST',{brand:'Browser',name:`Product ${String(i).padStart(2,'0')}`,volumeMl:100,sku:`E2E-${i}`,purchasePrice:2,salePrice:10,stockQuantity:100,minStockQuantity:5,maxSaleVolumeMl:100});if(i===0)product=p;}
  await request(`/perfumes/${product.id}/image`,'PATCH',{imageDataUrl:'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII='});
  const csp=(await readFile(path.join(root,'frontend/nginx.server.conf'),'utf8')).match(/Content-Security-Policy "([^"\n]+)"/)[1];
  const dist=path.join(root,'frontend/dist');
  server=createServer(async(req,res)=>{
    try {
      if(req.url.startsWith('/api/')){
        const chunks=[];for await(const chunk of req)chunks.push(chunk);
        const upstream=await fetch(api+req.url,{method:req.method,headers:{'Content-Type':'application/json',...(req.headers.authorization?{Authorization:req.headers.authorization}:{}) ,...(req.headers['idempotency-key']?{'Idempotency-Key':req.headers['idempotency-key']}:{})},body:['GET','HEAD'].includes(req.method)?undefined:Buffer.concat(chunks)});
        res.writeHead(upstream.status,{'Content-Type':'application/json'});res.end(await upstream.text());return;
      }
      const url=new URL(req.url,'http://localhost');const file=url.pathname.startsWith('/assets/')?path.join(dist,url.pathname):path.join(dist,'index.html');
      res.writeHead(200,{'Content-Type':file.endsWith('.js')?'text/javascript':file.endsWith('.css')?'text/css':'text/html','Content-Security-Policy':csp});res.end(await readFile(file));
    }catch{res.writeHead(500);res.end();}
  });
  await new Promise(r=>server.listen(0,'127.0.0.1',r));
  browser=await chromium.launch({channel:process.env.BROWSER_CHANNEL||'msedge',headless:true});
  const context=await browser.newContext();await context.addInitScript(({auth,user})=>{if(!localStorage.getItem('bay_auth_session')){localStorage.setItem('bay_access_token',auth.accessToken);localStorage.setItem('bay_refresh_token',auth.refreshToken);localStorage.setItem('bay_auth_user',JSON.stringify(user));localStorage.setItem('bay_auth_session','live-test');}},{auth,user});
  const page=await context.newPage();const errors=[];page.on('pageerror',e=>errors.push(e.message));
  await page.goto(`http://127.0.0.1:${server.address().port}`);
  await page.locator('[data-action="add-to-cart"]').first().waitFor();
  assert.equal(await page.locator('[data-action="add-to-cart"]').count(),10);
  await page.locator('[data-action="page-next"][data-page-key="cash"]').click();
  await page.locator('[data-action="add-to-cart"][data-id="11"]').waitFor();
  await page.locator('[data-action="page-go"][data-page-key="cash"][data-page="1"]').click();
  await page.locator(`[data-action="add-to-cart"][data-id="${product.id}"]`).waitFor();
  await page.locator(`[data-action="open-product-photo"][data-id="${product.id}"]`).click();
  await page.locator('.image-preview img').waitFor();await page.locator('[data-action="close-modal"]').first().click();
  await page.locator('[data-page="warehouse"]').first().click();
  await page.locator('.inventory-card').first().waitFor();assert.equal(await page.locator('.inventory-card').count(),10);
  await page.setViewportSize({width:470,height:764});
  const card=page.locator(`.inventory-card[data-id="${product.id}"]`);
  await card.locator('.product-photo').waitFor();
  assert.equal(await card.locator('.inventory-visual').evaluate(el=>getComputedStyle(el).height),'260px');
  assert.equal(await card.locator('.product-photo').evaluate(el=>getComputedStyle(el).objectFit),'contain');
  const replacement=await page.evaluate(()=>{const canvas=document.createElement('canvas');canvas.width=180;canvas.height=360;const ctx=canvas.getContext('2d');ctx.fillStyle='#e4dcc6';ctx.fillRect(0,0,180,360);ctx.fillStyle='#5c5e49';ctx.fillRect(45,40,90,280);ctx.fillStyle='white';ctx.font='22px Arial';ctx.fillText('BAY',65,190);return canvas.toDataURL('image/png');});
  await card.locator('h3').click();
  const chooserPromise=page.waitForEvent('filechooser');
  await page.locator('[data-action="replace-product-photo"]').click();
  const chooser=await chooserPromise;
  await chooser.setFiles({name:'replacement.png',mimeType:'image/png',buffer:Buffer.from(replacement.split(',')[1],'base64')});
  await page.waitForFunction(()=>document.querySelector('.inventory-card .product-photo')?.getAttribute('src')?.length>300);
  await page.locator('[data-action="close-modal"]').first().click();
  await page.reload();
  // Navigation is intentionally reset to cash after reload; re-open warehouse.
  await page.locator('[data-action="toggle-sidebar"]').click();
  await page.locator('[data-page="warehouse"]').first().click();
  await card.locator('.product-photo').waitFor();
  assert.ok((await card.locator('.product-photo').getAttribute('src')).length>300);
  const contained=await card.evaluate(el=>{const box=el.querySelector('.inventory-visual').getBoundingClientRect(),image=el.querySelector('.product-photo').getBoundingClientRect();return image.top>=box.top && image.bottom<=box.bottom && image.left>=box.left && image.right<=box.right;});
  assert.ok(contained,'Portrait photo must fit completely inside the mobile visual');
  await card.evaluate(el=>el.scrollIntoView({block:'start'}));
  await page.screenshot({path:path.join(root,'target/mobile-inventory-feedback.png'),animations:'disabled'});
  await page.locator('[data-action="toggle-sidebar"]').click();
  assert.equal(await page.locator('.sidebar .brand-mark').innerText(),'BAY');
  assert.equal(await page.locator('.brand-copy').innerText(),'BAY Parfume');
  await page.locator('[data-page="settings"]').click();
  assert.equal(await page.locator('.setting-row').count(),0);
  assert.equal(await page.locator('#sales-settings-form .panel-head p').count(),0);
  await page.screenshot({path:path.join(root,'target/mobile-settings-feedback.png')});
  await page.setViewportSize({width:1280,height:900});
  await page.locator('[data-page="cash"]').first().click();
  await Promise.all([
    page.waitForResponse(response => response.url().includes('/workspace/perfumes?') && response.url().toLowerCase().includes('prodcut')),
    page.locator('#product-search').fill('Prodcut 00')
  ]);
  await page.waitForFunction(() => document.querySelectorAll('[data-action="add-to-cart"]').length === 1);
  await page.locator(`[data-action="add-to-cart"][data-id="${product.id}"]`).click();
  const quantity=page.locator('[data-qty-input]');
  await quantity.fill('10');
  await page.getByText('Масло: 6 мл · Парфюмерная вода: 4 мл',{exact:true}).waitFor();
  await quantity.fill('1');
  await page.getByText('Масло: 0,6 мл · Парфюмерная вода: 0,4 мл',{exact:true}).waitFor();
  let first=true;const keys=[];
  await page.route('**/api/sales',async route=>{if(route.request().method()!=='POST')return route.continue();keys.push(route.request().headers()['idempotency-key']);const response=await route.fetch();assert.equal(response.status(),200);if(first){first=false;return route.abort('connectionreset');}await route.fulfill({response});});
  await page.locator('[data-action="checkout"]').click();
  await page.getByText('Проверить результат продажи',{exact:true}).waitFor();
  await page.reload();await page.getByText('Проверить результат продажи',{exact:true}).waitFor();
  await page.getByText('Проверить результат продажи',{exact:true}).click();
  await page.waitForFunction(()=>!Object.keys(localStorage).some(k=>k.startsWith('bay_pending_checkout_')));
  // Wait for the successful response handler before asserting persistence.
  await page.locator('[data-action="add-to-cart"]').first().waitFor();
  const sales=await request('/workspace/sales?size=20');assert.equal(sales.total,1);assert.equal(keys.length,2);assert.equal(keys[0],keys[1]);
  const stock=await request('/workspace/perfumes?size=100');assert.equal(stock.items.find(p=>p.id===product.id).stockQuantity,99.4);
  await page.locator('.sale-detail-table .mixture-recipe').waitFor();
  assert.equal(await page.locator('.sale-detail-table .mixture-recipe').innerText(),'Масло: 0,6 мл · Парфюмерная вода: 0,4 мл');
  await page.screenshot({path:path.join(root,'target/mixture-receipt.png'),animations:'disabled'});
  const report=await request(`/reports/cash-shifts/${shift.id}`);assert.equal(report.revenue,10);assert.equal(report.costOfGoods,1.2);assert.equal(report.expectedCash,110);assert.deepEqual(errors,[]);
  console.log('PASS live PostgreSQL + Java + browser: server pagination and warehouse, on-demand photo, committed checkout with lost response, reload retry same key, one sale/stock decrement, SQL report');
} finally {
  // Abort server keep-alive sockets before waiting for close; terminate only this child JVM.
  if(server)server.closeAllConnections();
  const exited=new Promise(r=>java.once('exit',r));java.kill('SIGKILL');
  if(browser)await browser.close();if(server)await new Promise(r=>server.close(r));
  let exitTimer;
  try { await Promise.race([exited,new Promise((_,reject)=>{exitTimer=setTimeout(()=>reject(new Error('Child JVM did not terminate')),5000);})]); }
  finally { clearTimeout(exitTimer); java.stdout.destroy(); java.stderr.destroy(); log.end(); }
  sql(`DROP SCHEMA ${schema} CASCADE`);
  console.log('PASS live test cleanup: JVM stopped and isolated schema removed');
}
