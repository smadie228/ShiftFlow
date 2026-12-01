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
newBatchId:()=> 'local/'+crypto.randomUUID(),appVersion:()=> '9.3 · Demo',homeShortcutPinned:()=>true,readAppearance:()=>demoTheme,setAppearance:v=>{demoTheme=v;},readCashBook:()=>demoCash,saveCashBook:v=>{demoCash=v;return true;},cashPrivacy:()=>{},cashSchedule:()=>{},cashReminderStatus:()=>JSON.stringify({notifications:true,exact:true}),takeCashOpen:()=>false
},{get:(o,k)=>o[k]||(()=> '')});
</script>"""
with tempfile.TemporaryDirectory(prefix='shiftflow-preview-') as tmp:
    p=Path(tmp);shutil.copy2(root/'native/assets/module-art.webp',p/'module-art.webp');page=p/'preview.html';page.write_text(html.replace('<script>',mock+'<script>',1),encoding='utf-8')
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
        assert js("document.documentElement.scrollWidth<=innerWidth")
        target=root/'docs/screenshots';target.mkdir(parents=True,exist_ok=True)
        def screenshot(name):
            time.sleep(.25)
            (target/name).write_bytes(base64.b64decode(call('Page.captureScreenshot',{'format':'png'})['data']))
        js("setAppearance86('dark');$('shiftNavHome').click();window.scrollTo(0,0)")
        screenshot('home-dark.png')
        js("setAppearance86('light');$('shiftNavHome').click();window.scrollTo(0,0)")
        screenshot('home-light.png')
        js("setAppearance86('dark');showProducts86('all');$('list').scrollIntoView({block:'start'});")
        screenshot('products.png')
        js("$('shiftNavCash91').click();")
        js("[...$('cashBody').querySelectorAll('button')].find(b=>b.textContent==='Тестовый подсчёт').click()")
        assert js("cashMode==='test'&&cashData.active===null&&document.querySelectorAll('.cash-denom').length===13")
        screenshot('cash.png')
        js("$('cashCloseScreen').click();$('shiftNavHome').click();$('openMorning').click();")
        assert js("document.querySelectorAll('.wizard-product').length===7")
        screenshot('morning.png')
        js("$('closeMorning').click();showProducts86('all');$('bulkTransfer').click()")
        assert js("morningQueue===null&&Native.liveEnabled()===false")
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
        ws.close()
    finally:
        browser.terminate()
        try:browser.wait(timeout=5)
        except subprocess.TimeoutExpired:browser.kill();browser.wait()
