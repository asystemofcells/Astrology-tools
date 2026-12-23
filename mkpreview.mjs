// Packs the built site into a few files for a private preview page.
import { readFileSync, writeFileSync, mkdirSync, readdirSync, rmSync, copyFileSync } from 'node:fs';
import { resolve, dirname } from 'node:path';
const D=process.env.DIST, O=process.env.OUT;
rmSync(O,{recursive:true,force:true}); mkdirSync(O+'/a',{recursive:true});
const files=readdirSync(D,{recursive:true}).map(String), html=files.filter(f=>f.endsWith('index.html'));
const out={en:{},hi:{},bn:{},or:{}}, terms={en:{},hi:{},bn:{},or:{}}; let big='',small='';
for(const f of html){ const p=f.replace(/index\.html$/,''), l=(p.match(/^(hi|bn|or)\//)||[,'en'])[1];
  if(l!=='en'&&/^..\/method\/.+/.test(p))continue;
  let h=readFileSync(resolve(D,f),'utf8');
  const m=h.match(/<div class="mangal[^]*?<\/svg>\s*<span class="word" lang="hi">लाभ<\/span>\s*<\/div>\s*<p class="mantra"[^]*?<\/p>\s*<\/div>/); if(!m)throw f;
  if(p==='')big=m[0]; else if(!small)small=m[0]; h=h.replace(m[0],p===''||/^..\/$/.test(p)?'%%BIG%%':'%%SMALL%%');
  h=h.replace(/<link rel="(canonical|alternate)"[^>]*>/g,'').replace(/<meta (property="og|name="robots)[^>]*>/g,'').replace(/<script type="application\/ld\+json">[^]*?<\/script>/,'');
  h=h.replace(/(href|src)="\/(_astro\/[^"]*|[a-z]+\.(?:js|svg))"/g,(_,k,q)=>`${k}="a/${q.split('/').pop()}"`).replace(/"root":"\/"/g,'"root":"a/"');
  const t=p.match(/term\/([^/]+)\/$/); if(t){terms[l][t[1]]=[h.match(/<title>([^]*?)<\/title>/)[1],h.match(/<main id="main">([^]*?)<\/main>/)[1]];}else out[l][p]=h; }
for(const l in out){writeFileSync(`${O}/a/pages-${l}.json`,JSON.stringify(out[l]));writeFileSync(`${O}/a/terms-${l}.json`,JSON.stringify(terms[l]));}
writeFileSync(O+'/a/mangal.json',JSON.stringify([big,small]));
for(const f of files)if((/^_astro\/.+\.(css|woff2)$/.test(f)||/^[a-z-]+\.(js|json|svg)$/.test(f))){let b=readFileSync(resolve(D,f));if(f.endsWith('.css'))b=b.toString().replace(/url\(\/_astro\//g,'url(').replace(/,\s*url\([^)]*\.woff\)\s*format\(["']?woff["']?\)/g,'');writeFileSync(`${O}/a/${f.split('/').pop()}`,b);}
// Runs inside every page: turns the site's own addresses into addresses of this preview.
const shim=`<script>document.addEventListener('click',function(e){var a=e.target.closest&&e.target.closest('a');if(!a||a.target==='_blank')return;var h=a.getAttribute('href')||'';if(h.slice(0,3)==='../')h='/method/'+h.slice(3);if(h.charAt(0)!=='/')return;e.preventDefault();var q=h.slice(1).split('?');location.href='page.html?p='+encodeURIComponent(q[0])+(q[1]?'&'+q[1]:'')},true)</script>`;
writeFileSync(O+'/page.html',`<!DOCTYPE html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Preview page</title><style>body{background:#FBF3E4;font:16px sans-serif;color:#6E5544;padding:40px}</style></head><body><p id="w">Opening the page…</p><script>
(function(){
  var SHIM=${JSON.stringify(shim).replace(/<\//g,'<\\/')};
  var p=new URLSearchParams(location.search).get('p')||'',l=(p.match(/^(hi|bn|or)\\//)||[0,'en'])[1],pre=l==='en'?'':l+'/',t=p.match(/term\\/([^/]+)\\/$/);
  if(l!=='en'&&/^..\\/method\\/.+/.test(p)){p=p.slice(3);l='en'}
  var j=function(f){return fetch('a/'+f).then(function(r){return r.json()})};
  Promise.all([j('pages-'+l+'.json'),j('mangal.json'),t?j('terms-'+l+'.json'):null]).then(function(r){
    var h=r[0][t?pre+'about/':p];
    if(t&&r[2][t[1]])h=h.replace(/<title>[^]*?<\\/title>/,function(){return '<title>'+r[2][t[1]][0]+'</title>'}).replace(/<main id="main">[^]*?<\\/main>/,function(){return '<main id="main">'+r[2][t[1]][1]+'</main>'});
    if(!h){document.getElementById('w').textContent='This page is not in the preview.';return}
    h=h.replace('%%BIG%%',function(){return r[1][0]}).replace('%%SMALL%%',function(){return r[1][1]}).replace('</head>',function(){return SHIM+'</head>'});
    document.open();document.write(h);document.close();
  }).catch(function(){document.getElementById('w').textContent='The page could not be opened. Please reload.'});
})();
</script></body></html>`);
writeFileSync(O+'/index.html',`<!DOCTYPE html><html lang="en"><head><meta charset="utf-8"><title>Shashwata Baliga website preview</title><meta name="claude:search" content="Preview of a Vedic astrologer's website in four languages: home, topic guides, Panchang and birth chart tools, booking, about. Saffron and gold look with a marigold garland at the top."><meta name="viewport" content="width=device-width,initial-scale=1"><style>html,body{margin:0;height:100%;background:#FBF3E4}iframe{border:0;width:100%;height:100%;display:block}</style></head><body><iframe src="page.html" title="Website preview"></iframe></body></html>`);
