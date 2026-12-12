(p=>{
 const selectors={
 actions:'[data-e2e="like-icon"],[data-e2e="like-count"],[data-e2e="comment-icon"],[data-e2e="comment-count"],[data-e2e="share-icon"],[data-e2e="share-count"],[data-e2e="browse-like"],[data-e2e="browse-comment"],[data-e2e="browse-share"],[data-e2e="undefined-ButtonActionItem"],[class*="DivActionItemContainer"]',
 caption:'[data-e2e="video-desc"],[data-e2e="browse-video-desc"],[data-e2e="video-description"],[class*="DivVideoDescription"]',
 bars:'[data-e2e="nav-bar"],[data-e2e="bottom-nav"],[data-e2e="top-nav"],[class*="DivBottomNav"],[class*="DivHeaderContainer"],nav,header',
 promo:'[data-e2e="open-in-app"],[data-e2e="open-app"],[class*="OpenAppBanner"],[class*="DivOpenApp"]'
 }
 let css=document.createElement('style')
 css.textContent=Object.keys(selectors).filter(k=>p[k]).map(k=>selectors[k]+'{display:none!important}').join('\n')
 document.documentElement.appendChild(css)
 function init(video){
   if(p.speed) video.playbackRate=p.speed
   if(p.mute) video.muted=true
 }
 document.querySelectorAll('video').forEach(init)
 document.addEventListener('loadedmetadata',e=>{if(e.target instanceof HTMLVideoElement)init(e.target)},true)
 if(!p.skip) return
 const clean=x=>x.toLowerCase().normalize('NFKC').replace(/[^a-z0-9а-яё]+/gi,'')
 const rules=(p.rules||'мусор дропа, rubup, рубап').split(/[,;\n]/).map(clean).filter(x=>x.length>=3)
 const seen=new WeakMap()
 const card='article,[data-e2e="recommend-list-item-container"],[data-e2e="feed-video"],[data-e2e="video-player-container"]'
 function active(){
   let best=0,result
   for(const v of document.querySelectorAll('video')){
     const r=v.getBoundingClientRect()
     const area=Math.max(0,Math.min(innerHeight,r.bottom)-Math.max(0,r.top))*Math.max(0,Math.min(innerWidth,r.right)-Math.max(0,r.left))
     if(area>best && !v.paused && !v.ended && getComputedStyle(v).visibility!=='hidden'){best=area;result=v}
   }
   return result
 }
 function inspect(){
   if(document.hidden)return
   const v=active()
   if(!v)return
   const id=v.currentSrc||v.src||'local'
   if(seen.get(v)===id)return
   let words=[]
   for(const track of Array.from(v.textTracks)){
     if(!['subtitles','captions'].includes(track.kind))continue
     if(track.mode==='disabled')track.mode='hidden'
     for(const cue of Array.from(track.activeCues||[]))words.push(cue.text||'')
   }
   const item=v.closest(card)||v.parentElement
   for(const el of item.querySelectorAll('[data-e2e="video-subtitle"],[data-e2e="video-caption"],[data-e2e="subtitle"],[class*="DivSubtitle"],[class*="DivCaptionText"]')){
     if(el.getClientRects().length)words.push(el.textContent)
   }
   if(!words.some(w=>rules.some(rule=>clean(w).includes(rule))))return
   const next=document.querySelector('[data-e2e="arrow-right"],[data-e2e="arrow-down"],button[aria-label="Next video"],button[aria-label="Следующее видео"]')
   const cards=Array.from(document.querySelectorAll(card)).filter(c=>c.querySelector('video')&&!c.parentElement.closest(card))
   const index=cards.findIndex(c=>c.contains(v))
   if(next&&next.getClientRects().length&&!next.disabled)next.click()
   else if(index>=0&&cards[index+1])cards[index+1].scrollIntoView({block:'center'})
   else return
   seen.set(v,id)
 }
 setInterval(inspect,450)
})
