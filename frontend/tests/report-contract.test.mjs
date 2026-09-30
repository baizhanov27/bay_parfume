import test from 'node:test';
import assert from 'node:assert/strict';
import { createReportResource, reportForRange } from '../src/features/reports/resource.js';
import { metricCard } from '../src/shared/ui/metric-card.js';
import { setBusinessTimeZone, formatDate, calendarRange } from '../src/shared/lib/formatters.js';
import { ownSales, shiftRevenue } from '../src/features/sales/summary.js';
import { itemMaxVolume } from '../src/features/inventory/catalog.js';
const deferred = () => { let resolve, reject; const promise=new Promise((a,b)=>{resolve=a;reject=b;});return {promise,resolve,reject}; };
test('failed period never retains previous report or supplies another range',async()=>{
 const resource=createReportResource({get:async path=>{if(path==='fail')throw new Error('Unavailable');return {revenue:100};},sessionKey:()=>1});
 await resource.load({from:'2026-09-01',to:'2026-09-01'},'ok');
 assert.equal(reportForRange(resource,{from:'2026-09-01',to:'2026-09-30'}),null);
 await resource.load({from:'2026-09-01',to:'2026-09-30'},'fail');
 assert.equal(resource.state.data,null);assert.equal(resource.state.error,'Unavailable');assert.equal(resource.state.range.to,'2026-09-30');
});
test('out of order report and old session responses cannot replace current range',async()=>{
 const first=deferred(), second=deferred(); let session=1;
 const resource=createReportResource({get:path=>path==='first'?first.promise:second.promise,sessionKey:()=>session});
 const a=resource.load({from:'A'},'first'),b=resource.load({from:'B'},'second');
 second.resolve({revenue:200});await b;first.resolve({revenue:100});await a;
 assert.equal(resource.state.data.revenue,200);assert.equal(resource.state.range.from,'B');
 const next=deferred();const other=createReportResource({get:()=>next.promise,sessionKey:()=>session});
 const c=other.load({from:'C'},'');session=2;other.reset();next.resolve({revenue:300});await c;assert.equal(other.state.data,null);
});
test('metric data is text even without a CSP',()=>{
 const attack='<img src=x onerror="globalThis.auditXss=1">';
 const html=metricCard(attack,attack,attack,'user');assert.ok(!html.includes('<img'));assert.ok(html.includes('&lt;img'));
});
test('business date handles midnight, different zone and leap year independently of browser zone',()=>{
 setBusinessTimeZone('Asia/Bishkek');assert.equal(formatDate('2026-09-24T19:00:00Z'),'2026-09-25');
 setBusinessTimeZone('America/New_York');assert.equal(formatDate('2026-09-25T01:00:00Z'),'2026-09-24');
 assert.deepEqual(calendarRange('month','2024-02-15'),{from:'2024-02-01',to:'2024-02-29'});
 assert.equal(formatDate('2024-02-29'),'2024-02-29');setBusinessTimeZone('Asia/Bishkek');
});
test('seller identity, shift totals and bottle cap match API',()=>{
 const sales=[{traderId:1,traderFullName:'Same',shiftId:5,totalAmount:10},{traderId:2,traderFullName:'Same',shiftId:6,totalAmount:20}];
 assert.equal(ownSales(sales,1).length,1);assert.equal(shiftRevenue(sales,5),10);
 assert.equal(itemMaxVolume({kind:'BOTTLE',stock:5001}),5000);assert.equal(itemMaxVolume({kind:'BOTTLE',stock:0}),0);
});
