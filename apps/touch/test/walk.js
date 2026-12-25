// Walks through both Ubuntu Touch pages in Chromium 86, one step older than the web engine of the phone (87), at a phone's size and by touch.
//   python3 apps/touch/package.py; cd /somewhere; npm i chrome-aws-lambda@5.3.1 puppeteer-core@5.3.1; NODE_PATH=node_modules node <here>/walk.js <repository>/dist/touch <pictures folder>
// The page draws itself, so the walk taps where the words are and checks what was kept on the phone.
process.env.AWS_LAMBDA_FUNCTION_NAME = 'x'; process.env.AWS_EXECUTION_ENV = 'AWS_Lambda_nodejs12.x'; process.env.LD_LIBRARY_PATH = '/tmp/aws/lib:/tmp/swiftshader';
const chrome = require('chrome-aws-lambda'), fs = require('fs'), path = require('path');
const [, , dist, shots] = process.argv; fs.mkdirSync(shots, { recursive: true });
const wait = ms => new Promise(r => setTimeout(r, ms)); const bad = [];
const check = (ok, what) => { console.log(ok ? 'ok   ' : 'FAIL ', what); if (!ok) bad.push(what); };
async function open(browser, app, w = 412, h = 824) {
  const p = await browser.newPage(); await p.setViewport({ width: w, height: h, deviceScaleFactor: 1.5, hasTouch: true, isMobile: true });
  p.on('pageerror', e => { check(false, app + ' error: ' + String(e).slice(0, 500)); }); p.on('request', r => { if (/^https?:/.test(r.url())) check(false, app + ' went to the network: ' + r.url()); });
  const t = Date.now(); await p.goto('file://' + path.resolve(dist, app + '-20.04', 'www', 'index.html')); await p.waitForFunction(() => !document.getElementById('wait'), { timeout: 60000 }); await wait(2500); console.log(app, 'drew after', Date.now() - t - 2500, 'ms');
  let n = 0; p.shot = name => p.screenshot({ path: path.join(shots, `${app}-${w}-${++n}-${name}.png`) }); p.tap2 = async (x, y, ms = 900) => { await p.touchscreen.tap(x, y); await wait(ms); };
  p.keep = k => p.evaluate(k => { const v = localStorage.getItem(k); return v && atob(v); }, k); return p;
}
(async () => {
  const browser = await chrome.puppeteer.launch({ args: [...chrome.args.filter(a => !/gpu|single|gl=/.test(a)), '--no-sandbox', '--use-gl=swiftshader', '--allow-file-access-from-files'], executablePath: await chrome.executablePath, headless: true });
  let p = await open(browser, 'panchang'); const tab = i => p.tap2(412 / 5 * (i + .5), 800, 1500);
  await p.shot('first'); await p.tap2(150, 360); await p.shot('chosen');
  // the button moves up once a city is chosen: find it by trying the places it can be in
  for (let y = 340; y < 760 && !(await p.keep('panchang/settings.json') || '').includes('setup'); y += 22) await p.tap2(70, y, 400);
  await wait(3500); let s = JSON.parse(await p.keep('panchang/settings.json')); check(s.setup === '1', 'a city is chosen and the first screen is left: ' + JSON.stringify(s)); check(s.place === 'indore', 'the city is Indore');
  await p.shot('today'); await tab(1); await wait(2500); await p.shot('dates'); await tab(3); await p.tap2(200, 122); await p.keyboard.type('ekadashi', { delay: 60 }); await wait(1500); await p.shot('guide-typed'); await tab(4); await p.shot('more');
  // a greeting card, from More to the picture file
  await tab(4); await p.tap2(200, 130, 2500); await p.shot('greeting'); await p.evaluate(() => { HTMLAnchorElement.prototype.click = function () { const name = this.download; fetch(this.href).then(r => r.arrayBuffer()).then(b => { window.card = [name, b.byteLength, String.fromCharCode.apply(null, new Uint8Array(b.slice(1, 4)))]; }); }; });
  for (let y = 380; y < 470 && !(await p.evaluate(() => window.card)); y += 20) await p.tap2(90, y, 2500);
  const card = await p.evaluate(() => window.card); check(card && /^greeting-.*\.png$/.test(card[0]) && card[1] > 20000 && card[2] === 'PNG', 'a greeting card is saved as a picture: ' + JSON.stringify(card)); await p.shot('greeting-saved');
  await p.close(); p = await open(browser, 'panchang'); await p.shot('again'); check(JSON.parse(await p.keep('panchang/settings.json')).place === 'indore', 'the choice is still there after a restart'); await p.close();
  p = await open(browser, 'panchang', 1000, 700); await p.shot('tablet'); await p.close();

  p = await open(browser, 'workbench'); await p.shot('first');
  await p.tap2(200, 268); await p.keyboard.type('long enough', { delay: 60 }); await p.tap2(200, 345); await p.keyboard.type('long enough', { delay: 60 }); await p.shot('password'); await p.tap2(66, 406, 9000); await p.shot('clients');
  const v = await p.evaluate(() => Object.keys(localStorage).join()); check(v.includes('workbench/charts.shv'), 'the locked chart file was made: ' + v); check((await p.keep('workbench/charts.shv') || '').startsWith('SHV1'), 'it is the same kind of file as on a computer');
  await browser.close();
  if (bad.length) { console.log('::error title=Ubuntu Touch walk::' + bad.join('%0A')); process.exit(1); }
})().catch(e => { console.log('::error title=Ubuntu Touch walk::' + String(e).slice(0, 800)); process.exit(1); });
