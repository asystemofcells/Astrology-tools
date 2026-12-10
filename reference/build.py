# Rebuilds index.html from src/. Run: python3 build.py
names=['astronomy.min.js','panchang.js','festivals.js','sky.js','i18n.js','guide.js','pages.js','app.js']
h=open('src/head.html').read()
js='\n;\n'.join(open('src/'+n).read() for n in names)
open('index.html','w').write(h+'<script>'+js+'</script>\n</body></html>')
