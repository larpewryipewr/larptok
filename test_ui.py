from playwright.sync_api import sync_playwright
from pathlib import Path
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
 p=b.new_page(viewport={'width':390,'height':844})
 p.on('pageerror',lambda e: print(e))
 p.route('http://localhost:3000/',lambda r:r.fulfill(path='app/src/main/assets/index.html',content_type='text/html'))
 p.goto('http://localhost:3000/')
 p.set_default_timeout(2000)
 p.get_by_text('Material 3').click()
 p.get_by_text('Кнопки реакций').click()
 p.get_by_text('Значок приложения').click()
 p.get_by_text('TikTok',exact=True).click()
 p.get_by_text('Системное подключение').click()
 p.fill('input','socks5://example.org:1080')
 p.get_by_text('Сохранить').click()
 p.reload()
 assert p.locator('.on').count()==1
 p.get_by_text('Задан для веб-ленты').wait_for()
 for w in [320,360,412,760]:
  p.set_viewport_size(dict(width=w,height=700))
  assert p.evaluate('document.documentElement.scrollWidth<=innerWidth')
 p.get_by_text('Сбросить настройки',exact=True).click()
 p.get_by_text('Сбросить',exact=True).click()
 assert p.locator('.on').count()==0
 print('UI OK')
 p.get_by_text('VLESS-подписка').click()
 p.get_by_role('button',name='Импортировать',exact=True).click()
 assert 'Android' in p.inner_text('#msg')
 p.keyboard.press('Escape')
 p.get_by_text('Скорость видео').click()
 p.get_by_text('1.5×',exact=True).click()
 assert p.evaluate("s.speed") == 1.5
 p.get_by_text('О проекте').click()
 assert 'TikTok You' in p.inner_text('article')
 p.keyboard.press('Escape')
 p.route('http://localhost:3000/feed',lambda r:r.fulfill(body='<header>top</header><div data-e2e="video-desc">caption</div><div data-e2e="like-icon">reaction</div><div data-e2e="open-in-app">ad</div><video></video>',content_type='text/html'))
 p.goto('http://localhost:3000/feed')
 p.evaluate(Path('app/src/main/assets/feed.js').read_text(),dict(speed=1.5,mute=True,actions=True,bars=True,caption=True,promo=True))
 assert p.locator('header:visible,div:visible').count()==0
 assert p.evaluate('document.querySelector("video").muted && document.querySelector("video").playbackRate===1.5')
 assert p.evaluate('''()=>{let v=document.createElement('video');document.body.append(v);v.dispatchEvent(new Event('loadedmetadata'));return v.muted && v.playbackRate===1.5}''')
 print('Feed fixture OK')
 p.goto('http://localhost:3000/')
 p.get_by_text('Пропуск рекламы по субтитрам').click()
 p.get_by_text('Фразы для пропуска').click()
 p.fill('#rules','rubup, example')
 p.get_by_text('Сохранить').click()
 p.get_by_text('VLESS-подписка').click()
 for client in ['Happ','INCY','v2rayNG']:
  p.locator('article').get_by_text(client).click()
  assert p.evaluate("clients[s.client]")==client
 p.keyboard.press('Escape')
 for name in ['Codex','Израиль · Countryballs']:
  p.get_by_text('Питомец').click()
  p.locator('article').get_by_text(name).click()
  assert p.locator('#mascot svg').count()==1
 p.get_by_text('Язык интерфейса').click()
 p.get_by_text('English').click()
 p.get_by_text('Interface language').click()
 p.get_by_text('Español').click()
 p.reload()
 assert p.evaluate('s.lang===2 && s.skip && s.rules==="rubup, example"')
 assert p.get_by_text('Subir vídeo').count()==1
 p.set_viewport_size(dict(width=320,height=700))
 assert p.evaluate('document.documentElement.scrollWidth<=innerWidth')
 p.goto('http://localhost:3000/feed')
 p.evaluate("""()=>{
 document.body.innerHTML='<article><video></video><span data-e2e="subtitle">neutral</span></article><article><video></video><span data-e2e="subtitle">rubup</span></article><button data-e2e="arrow-down">next</button>'
 window.count=0
 document.querySelector("button").onclick=()=>count++
 Object.defineProperty(document.querySelector("video"),'paused',{value:false})
 }""")
 p.evaluate(Path('app/src/main/assets/feed.js').read_text(),dict(skip=True))
 p.wait_for_timeout(600)
 assert p.evaluate('count')==0
 p.evaluate('document.querySelector("span").textContent="мусор ДРОПА"')
 p.wait_for_function('count===1')
 p.wait_for_timeout(700)
 assert p.evaluate('count')==1
 print('Languages, pets, client selection and subtitle filter OK')
