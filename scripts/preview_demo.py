from pathlib import Path
import tempfile,subprocess,time,json,urllib.request,base64,os,uuid,sys,shutil
import websocket
root=Path(__file__).resolve().parents[1]
html=(root/'native/assets/index.html').read_text(encoding='utf-8')
chrome=os.getenv('CHROME') or r'C:\Program Files\Google\Chrome\Application\chrome.exe'
mock=r"""<script>
var demoNow=Date.parse('2025-01-15T10:00:00+03:00'), OriginalDate=Date,demoJournal='',demoCash='',demoTheme='dark';
window.Date=class extends OriginalDate{constructor(...a){super(...(a.length?a:[demoNow]));}static now(){return demoNow;}};
window.confirm=()=>true;
window.Native=new Proxy({
readJournal:()=>demoJournal,readDraft:()=>'',saveJournal:s=>{demoJournal=s;return true;},liveEnabled:()=>false,actualTransferBusy:()=>false,transferScreenReady:()=>true,actualTransferState:()=> '{}',
newBatchId:()=> 'local/'+crypto.randomUUID(),appVersion:()=> '9.9 · Demo',homeShortcutPinned:()=>true,readAppearance:()=>demoTheme,setAppearance:v=>{demoTheme=v;},readCashBook:()=>demoCash,saveCashBook:v=>{demoCash=v;return true;},cashPrivacy:()=>{},cashSchedule:()=>{},cashReminderStatus:()=>JSON.stringify({notifications:true,exact:true}),takeCashOpen:()=>false
},{get:(o,k)=>o[k]||(()=> '')});
</script>"""
with tempfile.TemporaryDirectory(prefix='shiftflow-preview-') as tmp:
    p=Path(tmp);shutil.copy2(root/'native/assets/module-art.webp',p/'module-art.webp');shutil.copytree(root/'native/assets/season98',p/'season98');shutil.copytree(root/'native/assets/product99',p/'product99');page=p/'preview.html';page.write_text(html.replace('<script>',mock+'<script>',1),encoding='utf-8')
    browser=subprocess.Popen([chrome,'--headless=new','--no-first-run','--disable-extensions','--disable-background-networking','--disable-sync','--remote-debugging-port=0','--remote-debugging-address=127.0.0.1','--remote-allow-origins=*','--user-data-dir='+str(p/'profile'),page.as_uri()],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
    try:
        for i in range(60):
            if (p/'profile'/'DevToolsActivePort').exists():break
            time.sleep(.2)
        port=(p/'profile'/'DevToolsActivePort').read_text().splitlines()[0]
        tabs=json.load(urllib.request.urlopen('http://127.0.0.1:'+port+'/json/list',timeout=5))
        ws=websocket.create_connection(next(t['webSocketDebuggerUrl'] for t in tabs if t['type']=='page'),timeout=15,suppress_origin=True)
        seq=0
        def call(method,params=None):
            global seq
            seq+=1;ws.send(json.dumps({'id':seq,'method':method,'params':params or {}}))
            while True:
                result=json.loads(ws.recv())
                if result.get('id')==seq:
                    if 'error' in result:raise RuntimeError(result['error'])
                    return result.get('result',{})
        def js(code):
            r=call('Runtime.evaluate',{'expression':code,'returnByValue':True})
            if 'exceptionDetails' in r:raise RuntimeError('Preview JS failed')
            return r.get('result',{}).get('value')
        call('Emulation.setDeviceMetricsOverride',dict(width=390,height=844,deviceScaleFactor=2,mobile=True))
        for _ in range(40):
            if js("document.readyState==='complete'&&typeof selectShiftPage==='function'&&$('homeVerified92').textContent!=='—'"):break
            time.sleep(.2)
        assert js("document.querySelector('.hero .kicker').textContent.includes('ДЕМО')&&source.restaurant==='DEMO-001'")
        assert js("document.querySelectorAll('#list>.product-card').length===22")
        assert js("new Set([...document.querySelectorAll('#list>.product-card .product-art94')].map(e=>e.dataset.art94)).size===22")
        js("""window.art94Result=null;const urls=[...document.styleSheets[0].cssRules].flatMap(r=>[...r.cssText.matchAll(/data:image\\/webp;base64,[A-Za-z0-9+/=]+/g)].map(m=>m[0]));Promise.all([...new Set(urls)].map(src=>new Promise((resolve,reject)=>{const i=new Image();i.onload=()=>resolve(i.naturalWidth>0);i.onerror=()=>resolve(false);i.src=src}))).then(v=>window.art94Result={total:v.length,ok:v.filter(Boolean).length});""")
        for _ in range(50):
            if js("art94Result!==null"):break
            time.sleep(.1)
        assert js("art94Result.total===28&&art94Result.ok===28")
        print('PASS 28 distinct embedded WebP resources, all decode and match catalogue',flush=True)
        assert js("document.documentElement.scrollWidth<=innerWidth")
        target=root/'docs/screenshots';target.mkdir(parents=True,exist_ok=True)
        def screenshot(name):
            time.sleep(.25)
            (target/name).write_bytes(base64.b64decode(call('Page.captureScreenshot',{'format':'png'})['data']))
        js("setAppearance86('dark');$('shiftNavHome').click();window.scrollTo(0,0)")
        screenshot('home-dark.png')
        js("setAppearance86('light');$('shiftNavHome').click();window.scrollTo(0,0)")
        screenshot('home-light.png')
        js("setAppearance86('dark');showProducts86('all');window.scrollTo(0,$('list').getBoundingClientRect().top+window.scrollY-120);")
        screenshot('products.png')
        js("$('shiftNavCash91').click();")
        js("[...$('cashBody').querySelectorAll('button')].find(b=>b.textContent==='Тестовый подсчёт').click()")
        assert js("cashMode==='test'&&cashData.active===null&&document.querySelectorAll('.cash-denom').length===13")
        screenshot('cash.png')
        js("$('cashCloseScreen').click();$('shiftNavHome').click();$('openMorning').click();")
        assert js("document.querySelectorAll('.wizard-product').length===7&&new Set([...document.querySelectorAll('.wizard-product .product-art94')].map(x=>x.dataset.art94)).size===7")
        screenshot('morning.png')
        js("$('closeMorning').click();showProducts86('all');$('bulkTransfer').click()")
        assert js("morningQueue===null&&Native.liveEnabled()===false")
        js("Native.transferHold94=()=> 'rate';refreshOverview91(true);render();window.sent94=0;Native.startActualTransfer=()=>sent94++;startAllQueue(false)")
        assert js("morningQueue===null&&sent94===0&&!$('accessHold94').hidden&&$('bulkTransfer').disabled&&[...$('list').querySelectorAll('button')].filter(e=>e.textContent==='Перенести в QVALON').every(e=>e.disabled)")
        js("Native.transferHold94=()=>'';refreshOverview91(true);render()")
        assert js("$('accessHold94').hidden&&morningQueue===null&&sent94===0")
        print('PASS simulated access hold blocks all automatic launches, release never starts a queue',flush=True)
        assert js("document.querySelectorAll('.module-art93').length===4")
        js("window.sprite93=new Image();sprite93.src='module-art.webp'")
        for _ in range(20):
            if js("sprite93.complete&&sprite93.naturalWidth===160"):break
            time.sleep(.1)
        assert js("sprite93.complete&&sprite93.naturalWidth===160&&sprite93.naturalHeight===160")
        js("Native.actualTransferBusy=()=>true;Native.actualTransferProgress93=()=>JSON.stringify({status:'running',message:'Проверка формы',elapsedMs:2400});refreshTransferPulse93()")
        assert js("!$('transferActivity93').hidden&&$('transferPhase93').textContent==='Проверка формы · 2 с'")
        js("Native.actualTransferProgress93=()=>JSON.stringify({status:'paused',elapsedMs:5000});refreshTransferPulse93()")
        assert js("$('transferPhase93').textContent.includes('Пауза')")
        call('Emulation.setEmulatedMedia',{'features':[{'name':'prefers-reduced-motion','value':'reduce'}]})
        assert js("getComputedStyle(document.querySelector('.activity-dot93')).animationName==='none'")
        js("Native.actualTransferBusy=()=>false;refreshTransferPulse93()")
        assert js("$('transferActivity93').hidden")
        print('PASS 5 synthetic UI screenshots, local artwork, live stage and reduced motion; demo transfer remains disabled')

        # Synthetic zero-stock card: the quick action changes quantity only.
        js("""showProducts86('all');$('query').value='Руккола';opened.add('Руккола');render();
        window.a95=state.products['Руккола'].batches[0];
        manufacturerFields(a95).made.value='2025-01-13';
        manufacturerFields(a95).expiry.value='2025-01-14T08:30';
        a95.fields.find(f=>f.label==='Количество пакетов').value='3';
        persist(true);render();
        window.before95=JSON.stringify(a95.fields.filter(f=>f.label!=='Количество пакетов'));
        document.querySelector('#list .zero-arugula95').click();""")
        assert js("a95.fields.find(f=>f.label==='Количество пакетов').value==='0'&&JSON.stringify(a95.fields.filter(f=>f.label!=='Количество пакетов'))===before95")
        assert js("[...$('list').querySelectorAll('button')].some(b=>b.textContent==='Сверить сохранённую запись')")
        js("manufacturerFields(a95).expiry.value='2025-01-15T08:30';persist(true);render()")
        assert js("[...$('list').querySelectorAll('button')].some(b=>b.textContent==='Перенести в QVALON')")
        print('PASS 9.5 zero button changes only stock, past-date verification and current-date transfer are distinct',flush=True)
        # No rebuilding of an unchanged list or in-progress input on a status refresh.
        js("""window.card96=$('list').querySelector('.product-card');
        window.field96=card96.querySelector('input[type=number]');
        field96.focus();window.old96=field96.value;field96.value='17';
        refreshIdle96(true);window.nativeReturned();""")
        assert js("card96.isConnected&&field96.isConnected&&document.activeElement===field96&&field96.value==='17'")
        js("field96.value=old96;field96.blur();card96.open=false;refreshIdle96();window.nativeReturned()")
        assert js("card96.isConnected&&$('list').querySelector('.product-card')===card96&&!card96.open")
        print('PASS 9.6 status updates preserve open form, focus, pending input, and collapsed card identity',flush=True)
        js("""window.cp96='';Native.saveTransferCheckpoint=v=>{cp96=v;return true;};
        morningQueue={scope:'all',day:moscowNow().day,items:[{},{}],cursor:1,pending:true,absent:[]};
        stopMorningQueue('Synthetic interruption');""")
        assert js("morningQueue===null&&JSON.parse(cp96).cursor===1&&JSON.parse(cp96).pending===true")
        js("morningQueue={scope:'all',day:moscowNow().day,items:[{}],cursor:1,pending:false,absent:[]};stopMorningQueue('Synthetic completion')")
        assert js("morningQueue===null&&cp96===''")
        assert js("sent94===0")
        print('PASS interrupted queue retains checkpoint; completed queue clears it; no external launch',flush=True)
        # Responsive illustrated surfaces remain legible and do not grow the viewport.
        for width in (320,390,768,1024):
            call('Emulation.setDeviceMetricsOverride',dict(width=width,height=844,deviceScaleFactor=2,mobile=width<650))
            for theme in ('dark','light'):
                js(f"setAppearance86('{theme}');selectShiftPage('home');window.scrollTo(0,0)")
                assert js("document.documentElement.scrollWidth<=innerWidth")
                assert js("getComputedStyle($('homeTransfer91')).backgroundImage.includes('linear-gradient')&&getComputedStyle($('homeTransfer91')).backgroundImage.includes('data:image/webp')")
                js("showProducts86('all');$('query').value='';render()")
                assert js("document.documentElement.scrollWidth<=innerWidth&&document.querySelectorAll('#list .product-art94').length===22")
        print('PASS 8 responsive theme/width combinations, 22 product illustrations and scene layers',flush=True)
        # Verify the full local seasonal set, not just the visible header.
        js("""window.season98Result=null;Promise.all(Object.keys(forestNames98).flatMap(s=>Object.keys(forestPeriods98).map(p=>new Promise(resolve=>{const i=new Image();i.onload=()=>resolve(i.naturalWidth>0);i.onerror=()=>resolve(false);i.src=forestUrl98(s+'-'+p);})))) .then(v=>window.season98Result=v);""")
        for _ in range(60):
            if js("season98Result!==null"):break
            time.sleep(.1)
        assert js("season98Result.length===28&&season98Result.every(Boolean)")
        call('Emulation.setDeviceMetricsOverride',dict(width=390,height=844,deviceScaleFactor=2,mobile=True))
        js("setAppearance86('dark');$('message').textContent='';selectShiftPage('home');window.scrollTo(0,0);forestPreviewMode98={season:'winter',period:'night',key:'winter-night'};forestRefresh98()")
        for _ in range(30):
            if js("$('forestHero98').dataset.sceneKey98==='winter-night'"):break
            time.sleep(.1)
        assert js("$('forestHero98').dataset.sceneKey98==='winter-night'&&document.querySelectorAll('#forestHero98 img.shown98').length===1")
        screenshot('season-winter-night.png')
        js("$('forestAutoReturn98').click();showProducts86('all');$('query').value='';opened.add('Руккола');render()")
        js("""window.sample98=document.createElement('input');sample98.type='date';sample98.value='2025-01-15';sample98.max='2025-01-15';document.body.append(sample98);window.changes98=0;sample98.addEventListener('change',()=>changes98++);sample98.click()""")
        assert js("calendar98.open&&$('calGrid98').querySelectorAll('button').length===42")
        assert js("calendar98.querySelector('[data-date98=\"2025-01-16\"]').disabled")
        js("$('calYesterday98').click();$('calCancel98').click()")
        assert js("sample98.value==='2025-01-15'&&changes98===0&&!calendar98.open")
        js("sample98.click();$('calYesterday98').click();$('calApply98').click()")
        assert js("sample98.value==='2025-01-14'&&changes98===1&&!calendar98.open")
        js("sample98.click();$('calToday98').click()")
        screenshot('calendar.png')
        js("$('calCancel98').click();sample98.remove();window.dt98=document.createElement('input');dt98.type='datetime-local';dt98.value='2025-01-13T08:30';document.body.append(dt98);dt98.click();$('calToday98').click();$('calApply98').click()")
        assert js("dt98.value==='2025-01-15T08:30'&&!calendar98.open")
        js("dt98.value='';dt98.click();$('calToday98').click();$('calTime98').value='';$('calApply98').click()")
        assert js("dt98.value===''&&calendar98.open")
        js("window.closeCalendar98();dt98.remove();$('message').textContent='';$('query').value='Руккола';opened.add('Руккола');render()")
        js("window.realDate98=$('list').querySelector('.product-card input[type=date]');window.realValue98=realDate98.value;realDate98.scrollIntoView({block:'center'});realDate98.click()")
        assert js("calendar98.open&&cal98.input===realDate98")
        screenshot('calendar-product-dark.png')
        js("$('calCancel98').click();setAppearance86('light');realDate98.click()")
        assert js("calendar98.open&&realDate98.value===realValue98")
        screenshot('calendar-product-light.png')
        js("$('calCancel98').click()")
        assert js("realDate98.value===realValue98&&!calendar98.open")
        print('PASS 28 local seasonal images; preview and auto; calendar limits, cancel, exact date/time and empty time guard',flush=True)
        # Seven local variants for every product, all decode. Actual working fields are not replaced.
        js("""window.variant99Result=null;const keys=[...new Set([...document.styleSheets[0].cssRules].flatMap(r=>[...r.cssText.matchAll(/data-art94="([^"]+)"/g)].map(m=>m[1])))];Promise.all(keys.flatMap(k=>['ample','normal','late','soon','today','expired','unknown'].map(s=>new Promise(resolve=>{const i=new Image();i.onload=()=>resolve(i.naturalWidth>0);i.onerror=()=>resolve(false);i.src='product99/'+k+'/'+s+'.webp'})))).then(v=>window.variant99Result=v)""")
        for _ in range(80):
            if js("variant99Result!==null"):break
            time.sleep(.1)
        assert js("variant99Result.length===154&&variant99Result.every(Boolean)")
        js("""Native.transferHold94=()=>'';Native.actualTransferBusy=()=>false;$('message').textContent='';bulkQueueText='';morningQueueText='';$('bulkStatus').textContent='';showProducts86('all');$('query').value='';opened.clear();render();""")
        for _ in range(40):
            if js("[...$('list').querySelectorAll('.product-art94')].every(e=>e.dataset.loadedArt99)"):break
            time.sleep(.1)
        assert js("$('list').querySelectorAll('.product-art94').length===22&&[...$('list').querySelectorAll('.product-art94')].every(e=>e.dataset.loadedArt99)")
        for theme in ('dark','light'):
            js(f"setAppearance86('{theme}');window.scrollTo(0,0)")
            screenshot('products-top-'+theme+'.png')
            js("window.scrollTo(0,$('list').getBoundingClientRect().top+window.scrollY-$('list').previousElementSibling.offsetHeight-12)")
            screenshot('products-'+theme+'.png')
        # Force each storage state on the same existing drawing, not a second image.
        js("""$('query').value='Руккола';opened.add('Руккола');render();window.art99=$('list').querySelector('.product-art94');window.row99=art99.closest('.product-card');window.in99=row99.querySelector('input[type=number]');in99.focus();window.bef99=JSON.stringify(state);""")
        for stage in ('ample','normal','late','soon','today','expired','unknown'):
            js(f"paintProduct99(art99,'{stage}')")
            for _ in range(30):
                if js(f"art99.dataset.loadedArt99==='arugula/{stage}'"):break
                time.sleep(.05)
            assert js(f"art99.dataset.loadedArt99==='arugula/{stage}'&&row99.isConnected&&in99.isConnected&&document.activeElement===in99&&JSON.stringify(state)===bef99&&row99.querySelectorAll('.product-art94').length===1")
        # Actual stepper writes only the selected quantity field through existing handler.
        js("""window.q99=row99.querySelector('.quantity-step99');window.batch99=state.products['Руккола'].batches[0];window.other99=JSON.stringify(batch99.fields.filter(x=>x.label!=='Количество пакетов'));window.qold99=Number(q99.querySelector('input').value);q99.querySelector('[data-delta99="1"]').click()""")
        assert js("Number(batch99.fields.find(x=>x.label==='Количество пакетов').value)===qold99+1&&JSON.stringify(batch99.fields.filter(x=>x.label!=='Количество пакетов'))===other99")
        js("q99.querySelector('[data-delta99=\"-1\"]').click()")
        assert js("Number(batch99.fields.find(x=>x.label==='Количество пакетов').value)===qold99")
        js("Native.actualTransferBusy=()=>true;refreshProductEdit91()")
        assert js("[...q99.querySelectorAll('button')].every(b=>b.disabled)")
        # Integrated state transition follows the synthetic clock without rerendering a form.
        js("Native.actualTransferBusy=()=>false;refreshProductEdit91();$('query').value='Чизкейк';opened.add('Чизкейк с солёной карамелью');render()")
        js("""window.clockProduct99=state.products['Чизкейк с солёной карамелью'];window.clockBatch99=clockProduct99.batches[0];window.clockField99=clockBatch99.fields.find(f=>f.type==="datetime-local"&&/срок.*этикетк/i.test(f.label));window.oldDeadline99=clockField99.value;window.oldClock99=demoNow;clockField99.value='2025-01-15T10:05';window.clockArt99=$('list').querySelector('.product-art94');window.clockInput99=$('list').querySelector('input[type=number]');clockInput99.focus();refreshLiveCards();""")
        assert js("clockArt99.dataset.storage99==='today'")
        js("demoNow=Date.parse('2025-01-15T10:05:00+03:00');refreshLiveCards()")
        for _ in range(30):
            if js("clockArt99.dataset.loadedArt99==='cheesecake/expired'"):break
            time.sleep(.05)
        assert js("clockArt99.dataset.storage99==='expired'&&clockArt99.dataset.loadedArt99==='cheesecake/expired'&&clockInput99.isConnected&&document.activeElement===clockInput99")
        js("clockField99.value=oldDeadline99;demoNow=oldClock99;refreshLiveCards();clockInput99.blur()")
        print('PASS clock-driven main-image transition on the same form without losing focus',flush=True)
        js("opened.clear();$('query').value='';render();$('sortProducts99').value='name';$('sortProducts99').dispatchEvent(new Event('change'))")
        assert js("renderedNames96.length===22&&renderedNames96.every((n,i,a)=>i===0||a[i-1].localeCompare(n,'ru')<=0)")
        js("$('view').value='soon';render()")
        assert js("renderedNames96.every(n=>expiryMatches99(state.products[n],moscowNow(),n,'soon'))")
        js("$('sortProducts99').value='catalog';$('view').value='all';render()")
        print('PASS 154 local graded variants; exact main-image replacement, stable input/focus, quantity guard, sort and expiry filter',flush=True)
        for width in (320,390,768,1024):
            call('Emulation.setDeviceMetricsOverride',dict(width=width,height=844,deviceScaleFactor=2,mobile=width<650))
            for theme in ('dark','light'):
                js(f"setAppearance86('{theme}');showProducts86('all')")
                assert js("document.documentElement.scrollWidth<=innerWidth&&$('list').querySelectorAll('.product-art94').length===22")
                assert js("[...$('productFilters86').querySelectorAll('button')].every(e=>e.getBoundingClientRect().right<=innerWidth&&e.getBoundingClientRect().left>=0)")
                assert js("[...$('list').querySelectorAll('.product-title-row')].every(e=>getComputedStyle(e).display==='block'&&e.firstElementChild.getBoundingClientRect().width>=e.getBoundingClientRect().width-1)")
        print('PASS redesigned list at 8 theme/width combinations; all five filters visible and full-width names',flush=True)
        call('Emulation.setDeviceMetricsOverride',dict(width=390,height=844,deviceScaleFactor=2,mobile=True))
        for theme in ('dark','light'):
            js(f"setAppearance86('{theme}');selectShiftPage('settings');window.scrollTo(0,0)")
            screenshot('settings-'+theme+'.png')
            assert js("document.documentElement.scrollWidth<=innerWidth")
            js("showReportDay();window.scrollTo(0,0)")
            screenshot('reports-'+theme+'.png')
            assert js("document.documentElement.scrollWidth<=innerWidth")
        ws.close()
    finally:
        browser.terminate()
        try:browser.wait(timeout=5)
        except subprocess.TimeoutExpired:browser.kill();browser.wait()
