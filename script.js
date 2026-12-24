const OWNER='rtxfahim';


const REPO='FN-Launcher';
const API='https://api.github.com/repos/'+OWNER+'/'+REPO+'/releases?per_page=30';
const RELEASES='https://github.com/'+OWNER+'/'+REPO+'/releases';
const SOURCE_VERSION='https://raw.githubusercontent.com/rtxfahim/FN-Launcher/arena/1.0.11-ltw-pinned/version.properties';
const SOURCE_NOTES='https://raw.githubusercontent.com/rtxfahim/FN-Launcher/arena/1.0.11-ltw-pinned/docs/releases/v';
const FALLBACK_RELEASE={
 tag_name:'v1.0.11',
 name:'FN LAUNCHER 1.0.11 — LTW EGL Compatibility Hotfix',
 published_at:'2026-12-24T08:30:00Z',
 draft:false,
 prerelease:false,
 assets:[
  {name:'FN-LAUNCHER-1.0.11-arm64-v8a.apk',size:96606741,digest:'sha256:dc41b1bb4a74b4538f859adb1ac1eab303f18ed6f680a0ed991c327a72f5eba4',download_count:3,browser_download_url:'https://github.com/rtxfahim/FN-Launcher/releases/download/v1.0.11/FN-LAUNCHER-1.0.11-arm64-v8a.apk'},
  {name:'FN-LAUNCHER-1.0.11-armeabi-v7a.apk',size:95263019,digest:'sha256:a804b8512bba7c2bc109205f47f9a820c4b3b1179c3787549cfc97767dfb89ca',download_count:1,browser_download_url:'https://github.com/rtxfahim/FN-Launcher/releases/download/v1.0.11/FN-LAUNCHER-1.0.11-armeabi-v7a.apk'},
  {name:'FN-LAUNCHER-1.0.11-noruntime-arm64-v8a.apk',size:67496299,digest:'sha256:fc18398576303d5fc3e5af307d189d519aed2711e2630d9d4e1fc2ca4ef22b77',download_count:1,browser_download_url:'https://github.com/rtxfahim/FN-Launcher/releases/download/v1.0.11/FN-LAUNCHER-1.0.11-noruntime-arm64-v8a.apk'},
  {name:'FN-LAUNCHER-1.0.11-noruntime-armeabi-v7a.apk',size:66152585,digest:'sha256:89ddf1c3e0e443c66c89cad0453e1ebfdd04bd1f1cbb2e40ca8740204a87e25a',download_count:1,browser_download_url:'https://github.com/rtxfahim/FN-Launcher/releases/download/v1.0.11/FN-LAUNCHER-1.0.11-noruntime-armeabi-v7a.apk'},
  {name:'FN-LAUNCHER-1.0.11-noruntime.apk',size:119072580,digest:'sha256:7580f9664de80c05f40c8a6d2dd493add23d3c1e5b89ed63df7887764234a234',download_count:1,browser_download_url:'https://github.com/rtxfahim/FN-Launcher/releases/download/v1.0.11/FN-LAUNCHER-1.0.11-noruntime.apk'},
  {name:'FN-LAUNCHER-1.0.11.apk',size:148183009,digest:'sha256:10156d149852f3115318ce855f6de5299365bde14b3bbc9cff10f67a15979227',download_count:1,browser_download_url:'https://github.com/rtxfahim/FN-Launcher/releases/download/v1.0.11/FN-LAUNCHER-1.0.11.apk'},
  {name:'FN-LAUNCHER-noruntime.apk',size:119072580,digest:'sha256:7580f9664de80c05f40c8a6d2dd493add23d3c1e5b89ed63df7887764234a234',download_count:0,browser_download_url:'https://github.com/rtxfahim/FN-Launcher/releases/download/v1.0.11/FN-LAUNCHER-noruntime.apk'},
  {name:'FN-LAUNCHER.apk',size:148183009,digest:'sha256:10156d149852f3115318ce855f6de5299365bde14b3bbc9cff10f67a15979227',download_count:2,browser_download_url:'https://github.com/rtxfahim/FN-Launcher/releases/download/v1.0.11/FN-LAUNCHER.apk'},
  {name:'SHA256SUMS',size:782,digest:'sha256:checksums',download_count:1,browser_download_url:'https://github.com/rtxfahim/FN-Launcher/releases/download/v1.0.11/SHA256SUMS'}
 ]
};

const FALLBACK_RELEASE_HISTORY=[
 FALLBACK_RELEASE,
 {tag_name:'v1.0.10',assets:[{download_count:14}]},
 {tag_name:'v1.0.9',assets:[{download_count:8}]},
 {tag_name:'v1.0.8',assets:[{download_count:8}]},
 {tag_name:'v1.0.7',assets:[{download_count:36}]},
 {tag_name:'v1.0.6',assets:[{download_count:45}]},
 {tag_name:'debug-latest',prerelease:true,assets:[{download_count:11}]}
];

const $=id=>document.getElementById(id);
$('year').textContent=new Date().getFullYear();

function formatDate(value){
 if(!value)return 'DATE NOT PROVIDED';
 return new Date(value).toLocaleDateString(undefined,{year:'numeric',month:'short',day:'numeric'}).toUpperCase();
}
function sizeText(bytes){
 if(!Number.isFinite(bytes)||bytes<=0)return 'SIZE N/A';
 const mb=bytes/1048576;
 return mb>=1024?(mb/1024).toFixed(2)+' GB':mb.toFixed(1)+' MB';
}
function cleanVersion(value){return String(value||'').replace(/^v/i,'').replace(/-noruntime$/i,'');}
function versionParts(value){const match=/^(\d+)\.(\d+)\.(\d+)$/.exec(cleanVersion(value));return match?match.slice(1).map(Number):null;}
function compareVersions(a,b){
 const aa=versionParts(a),bb=versionParts(b);
 if(!aa||!bb)return 0;
 for(let i=0;i<3;i++){if(aa[i]!==bb[i])return aa[i]-bb[i];}
 return 0;
}
async function readSourceVersion(){
 try{
  const response=await fetch(SOURCE_VERSION,{cache:'no-store'});
  if(!response.ok)return null;
  const body=await response.text();
  const match=/^versionName=(\d+\.\d+\.\d+)$/m.exec(body);
  return match?match[1]:null;
 }catch(_){return null;}
}
function updateVersionLabels(version){
 const clean=cleanVersion(version);
 if(!clean)return;
 const pill=document.querySelector('.version-pill b');
 if(pill)pill.textContent='v'+clean;
 const heading=document.querySelector('#updates .section-heading h2 span');
 if(heading)heading.textContent=clean;
 const code=document.querySelector('#updates .changelog-top code');
 if(code)code.textContent='fn-launcher / release-notes / '+clean;
 const badge=document.querySelector('#updates .release-version');
 if(badge)badge.textContent='v'+clean;
 const notesLink=document.querySelector('#updates .changelog-bottom a');
 if(notesLink)notesLink.href='https://github.com/rtxfahim/FN-Launcher/blob/arena/1.0.11-ltw-pinned/docs/releases/v'+clean+'.md';
 const heroVersion=$('hero-version');
 if(heroVersion)heroVersion.textContent='FN LAUNCHER · '+clean.toUpperCase();
}
async function renderReleaseNotes(version,release){
 const list=document.querySelector('#updates .changelog ol');
 if(!list)return;
 let body=release&&cleanVersion(release.tag_name)===cleanVersion(version)?(release.body||''):'';
 if(!body){
  try{
   const response=await fetch(SOURCE_NOTES+cleanVersion(version)+'.md',{cache:'no-store'});
   if(response.ok)body=await response.text();
  }catch(_){}
 }
 if(!body)return;
 const changes=body.split(/^##\s+Changes\s*$/im).pop();
 const rows=changes.split(/\r?\n/).map(line=>line.trim()).filter(line=>/^[-*]\s+/.test(line));
 if(!rows.length)return;
 list.replaceChildren();
 rows.forEach((row,index)=>{
  const plain=row.replace(/^[-*]\s+/,'').trim();
  const match=/^\*\*(.+?)\*\*\s*[—–:-]\s*(.+)$/.exec(plain);
  const item=document.createElement('li');
  const number=document.createElement('span');
  number.className='change-no';
  number.textContent=String(index+1).padStart(2,'0');
  const content=document.createElement('div');
  const title=document.createElement('b');
  title.textContent=match?match[1]:plain.replace(/\*\*/g,'');
  content.append(title);
  if(match&&match[2]){
   const description=document.createElement('p');
   description.textContent=match[2];
   content.append(description);
  }
  item.append(number,content);
  list.append(item);
 });
}
function isNoRuntime(asset){return /noruntime|no[-_ ]?runtime/i.test(asset.name);}
function architecture(asset){
 const name=asset.name.toLowerCase();
 if(/arm64-v8a|aarch64|arm64/.test(name))return '64-bit ARM (ARM64)';
 if(/armeabi-v7a|armv7/.test(name))return '32-bit ARM (ARMv7)';
 if(/universal/.test(name))return 'Universal · 64-bit + 32-bit';
 return 'Universal build';
}
function deduplicateApks(assets){
 const unique=new Map();
 (assets||[]).filter(asset=>/\.apk$/i.test(asset.name)).forEach(asset=>{
  const cleanName=asset.name.replace(/-[0-9a-f]{7,}(?=\.apk$)/i,'');
  const key=asset.digest||(cleanName.toLowerCase()+':'+asset.size);
  const previous=unique.get(key);
  const stamped=/-[0-9a-f]{7,}\.apk$/i.test(asset.name);
  const previousStamped=previous&&/-[0-9a-f]{7,}\.apk$/i.test(previous.name);
  if(!previous||(previousStamped&&!stamped))unique.set(key,asset);
 });
 return Array.from(unique.values());
}
function isStableRelease(release){return !release.draft&&!release.prerelease;}
function recommendation(apks){
 const full=apks.filter(asset=>!isNoRuntime(asset));
 const candidates=full.length?full:apks;
 const score=asset=>{
  const name=asset.name.toLowerCase();
  if(/arm64-v8a|aarch64|arm64/.test(name))return 0;
  if(/universal/.test(name))return 1;
  if(/armeabi-v7a|armv7/.test(name))return 3;
  return 4;
 };
 return candidates.slice().sort((a,b)=>score(a)-score(b))[0]||apks[0];
}
function setReleasePage(anchor){
 anchor.href=RELEASES;
 anchor.removeAttribute('download');
 anchor.removeAttribute('target');
}
function setDirectDownload(anchor,asset){
 const url=asset&&asset.browser_download_url;
 if(!url||!/^https:\/\/github\.com\/rtxfahim\/FN-Launcher\/releases\/download\//i.test(url)){
  setReleasePage(anchor);return;
 }
 anchor.href=url;
 anchor.setAttribute('download','');
 anchor.removeAttribute('target');
 anchor.rel='noopener';
}
function makeOption(asset,release,recommended){
 const card=document.createElement('a');
 card.className='download-option'+(recommended?' recommended':'');
 setDirectDownload(card,asset);
 card.setAttribute('aria-label','Download '+asset.name);
 const badge=document.createElement('span');
 badge.className='option-badge';
 badge.textContent=recommended?'RECOMMENDED':'ALTERNATIVE BUILD';
 const title=document.createElement('strong');
 title.className='option-title';
 title.textContent=architecture(asset)+(isNoRuntime(asset)?' · No-runtime':' · Full');
 const detail=document.createElement('small');
 detail.className='option-detail';
 const name=asset.name.toLowerCase();
 let description=isNoRuntime(asset)?'Downloads the Java runtime when it is needed.':'Includes the launcher runtime.';
 if(/arm64-v8a|aarch64|arm64/.test(name))description='Recommended for most modern Android phones. '+description;
 else if(/armeabi-v7a|armv7/.test(name))description='For devices using 32-bit ARM. '+description;
 else if(/universal/.test(name))description='One APK for supported 64-bit and 32-bit ARM devices. '+description;
 detail.textContent=asset.name+' · '+sizeText(asset.size)+'. '+description;
 const action=document.createElement('span');
 action.className='option-download';
 const left=document.createElement('span');left.textContent='DOWNLOAD APK';
 const right=document.createElement('span');right.textContent='↓';right.setAttribute('aria-hidden','true');
 action.append(left,right);
 card.append(badge,title,detail,action);
 return card;
}
function renderOptions(assets,release){
 const root=$('download-assets');
 const apks=deduplicateApks(assets);
 if(!apks.length)return null;
 const best=recommendation(apks);
 root.replaceChildren();
 apks.forEach(asset=>root.append(makeOption(asset,release,asset.name===best.name)));
 return best;
}
function updateProjectStats(releases,stable){
 const total=(releases||[]).reduce((sum,release)=>sum+(release.assets||[]).reduce((n,asset)=>n+(Number(asset.download_count)||0),0),0);
 const downloads=$('project-downloads');
 if(downloads)downloads.textContent=total.toLocaleString();
 const latest=(stable||[])[0];
 if(latest){
  $('project-latest').textContent=latest.tag_name||latest.name||'LATEST';
  $('project-date').textContent=formatDate(latest.published_at);
 }else{
  $('project-latest').textContent='NOT PUBLISHED';
  $('project-date').textContent='PENDING';
 }
}
function keepFallbackDownload(message,version,latestStable){
 const target=cleanVersion(version);
 $('download-status').textContent=message;
 $('download-version').textContent=target?'RELEASE PREPARATION · v'+target.toUpperCase():'LATEST STABLE RELEASE NOT PUBLISHED';
 $('download-hint').textContent=latestStable
  ?'Latest signed stable version: '+latestStable+'. The next version will appear here automatically after it is published.'
  :'The stable APK download will become available automatically after the signed release is published.';
 $('hero-release-state').textContent=message;
 setReleasePage($('hero-download'));
 setReleasePage($('download-button'));
 const heroLabel=$('hero-download').querySelector('[data-download-label]');
 if(heroLabel)heroLabel.textContent='VIEW RELEASE STATUS';
 $('download-button').textContent='VIEW RELEASES PAGE ↗';
 const options=$('download-assets');
 if(options){
  options.replaceChildren();
  const link=document.createElement('a');
  link.className='download-option recommended';
  link.href=RELEASES;
  link.setAttribute('aria-label','View FN LAUNCHER releases');
  const badge=document.createElement('span');badge.className='option-badge';badge.textContent='WAITING FOR SIGNED RELEASE';
  const title=document.createElement('strong');title.className='option-title';title.textContent=target?'FN LAUNCHER '+target:'Latest stable APK';
  const detail=document.createElement('small');detail.className='option-detail';detail.textContent='The release page and download buttons will update automatically once the signed APK is published.';
  const action=document.createElement('span');action.className='option-download';action.textContent='VIEW RELEASES ↗';
  link.append(badge,title,detail,action);options.append(link);
 }
}
async function loadReleases(){
 const applyRelease=async (release,allReleases,isFallback)=>{
  const stableVersion=cleanVersion(release.tag_name);
  updateProjectStats(allReleases,[release]);
  updateVersionLabels(stableVersion);
  await renderReleaseNotes(stableVersion,release);
  const recommended=renderOptions(release.assets||[],release);
  $('download-version').textContent=(isFallback?'LATEST VERIFIED · ':'LATEST STABLE · ')+stableVersion.toUpperCase();
  if(recommended){
   setDirectDownload($('download-button'),recommended);
   $('download-button').textContent='DOWNLOAD RECOMMENDED APK ↓';
   $('download-status').textContent='FN LAUNCHER '+stableVersion+' is published. Choose your APK build below.';
   $('download-hint').textContent='Recommended for most modern Android phones: ARM64 full-runtime APK. All downloads open directly from GitHub.';
  }else{
   setReleasePage($('download-button'));
   $('download-button').textContent='VIEW RELEASES PAGE ↗';
   $('download-status').textContent='Release '+stableVersion+' is published, but no APK assets were found.';
   $('download-hint').textContent='Open the GitHub release page to check available files.';
  }
  if(isFallback){
   $('download-status').textContent='GitHub live refresh is temporarily unavailable. Showing the latest verified published release and its APK files.';
   $('download-hint').textContent='Release data last verified from GitHub on 24 Dec 2026. Live counters will refresh when the GitHub API is reachable.';
  }
 };
 try{
  const [response,sourceVersion]=await Promise.all([
   fetch(API,{headers:{Accept:'application/vnd.github+json'},cache:'no-store'}),
   readSourceVersion()
  ]);
  if(!response.ok)throw new Error('GitHub release API returned '+response.status);
  const data=await response.json();
  const releases=(Array.isArray(data)?data:[]).filter(release=>!release.draft);
  const stable=releases.filter(isStableRelease).sort((a,b)=>new Date(b.published_at||b.created_at||0)-new Date(a.published_at||a.created_at||0));
  const latestStable=stable[0];
  if(!latestStable)throw new Error('No stable GitHub release was returned');
  const stableVersion=cleanVersion(latestStable.tag_name);
  if(sourceVersion&&compareVersions(sourceVersion,stableVersion)>0){
   updateVersionLabels(sourceVersion);
   $('download-version').textContent='RELEASE PREPARATION · v'+sourceVersion.toUpperCase();
   $('download-status').textContent='FN LAUNCHER '+sourceVersion+' is being prepared. Latest published stable release: '+stableVersion+'.';
   $('download-hint').textContent='The next APK will appear here after its stable GitHub release is published.';
   updateProjectStats(releases,stable);
   return;
  }
  await applyRelease(latestStable,releases,false);
 }catch(error){
  console.warn('FN Launcher live GitHub release lookup failed; using verified release snapshot:',error);
  await applyRelease(FALLBACK_RELEASE,FALLBACK_RELEASE_HISTORY,true);
 }
}
function setupReveal(){
 if(window.matchMedia('(prefers-reduced-motion: reduce)').matches||!('IntersectionObserver'in window))return;
 const observer=new IntersectionObserver(entries=>{
  entries.forEach(entry=>{
   if(entry.isIntersecting){entry.target.classList.add('is-visible');observer.unobserve(entry.target);}
  });
 },{threshold:.1,rootMargin:'0px 0px -24px 0px'});
 document.querySelectorAll('.hero-copy,.hero-visual,.stats>div,.gallery-card,.fast-panel,.fast-points article,.fast-visuals figure,.fast-client-art,.wallpaper-card,.changelog,.theme-gallery article,.feature-detail-grid article,.team-person,.project-card,.download-box,.download-option,.community-wrap,.community-card,.footer-quick,.footer-community,.footer-grid,.section-heading,.gallery-grid,.theme-gallery,.feature-detail-grid,.faq-list').forEach((element,index)=>{
  element.classList.add('reveal');
  element.style.setProperty('--reveal-delay',(index%4)*45+'ms');
  observer.observe(element);
 });
}
const menu=$('menu');
const nav=$('nav');
menu.addEventListener('click',()=>{
 const open=nav.classList.toggle('open');
 menu.setAttribute('aria-expanded',String(open));
 menu.setAttribute('aria-label',open?'Close menu':'Open menu');
});
nav.querySelectorAll('a').forEach(link=>link.addEventListener('click',()=>{
 nav.classList.remove('open');menu.setAttribute('aria-expanded','false');
}));

// Hero headline loop: timed transitions, paused while hidden or reduced motion is enabled.
function initHeroSlides(){
 const root=$('hero-rotator');if(!root)return;
 const slides=Array.from(root.querySelectorAll('.hero-slide'));
 const bars=Array.from(document.querySelectorAll('.hero-slide-progress span'));
 if(slides.length<2)return;
 const reduce=window.matchMedia('(prefers-reduced-motion: reduce)').matches;
 let current=0,timer=null;
 function show(next){
  const old=current;slides[old].classList.remove('is-active');slides[old].classList.add('is-leaving');bars[old]?.classList.remove('is-active');
  current=(next+slides.length)%slides.length;slides[current].classList.remove('is-leaving');void slides[current].offsetWidth;slides[current].classList.add('is-active');bars[current]?.classList.add('is-active');
  window.setTimeout(()=>slides[old].classList.remove('is-leaving'),850);
 }
 function start(){if(reduce||document.hidden||timer)return;timer=window.setInterval(()=>show(current+1),4600);}
 function stop(){if(timer){window.clearInterval(timer);timer=null;}}
 document.addEventListener('visibilitychange',()=>document.hidden?stop():start());
 root.addEventListener('mouseenter',stop);root.addEventListener('mouseleave',start);
 start();
}

// Floating dock, active section state and top reading progress.
function initFloatingDock(){
 const header=$('site-header'),progress=$('scroll-progress'),links=Array.from(document.querySelectorAll('.dock-nav a[data-nav]'));
 let ticking=false;
 function update(){
  const max=document.documentElement.scrollHeight-window.innerHeight,ratio=max>0?window.scrollY/max:0;
  progress?.style.setProperty('--scroll-progress',String(ratio));
  header?.classList.toggle('is-scrolled',window.scrollY>28);ticking=false;
 }
 window.addEventListener('scroll',()=>{if(!ticking){ticking=true;window.requestAnimationFrame(update);}},{passive:true});update();
 if('IntersectionObserver'in window){
  const observer=new IntersectionObserver(entries=>{
   const visible=entries.filter(e=>e.isIntersecting).sort((a,b)=>b.intersectionRatio-a.intersectionRatio)[0];if(!visible)return;
   links.forEach(link=>{const active=link.dataset.nav===visible.target.id;link.classList.toggle('is-active',active);if(active)link.setAttribute('aria-current','location');else link.removeAttribute('aria-current');});
  },{rootMargin:'-22% 0px -60% 0px',threshold:[0,.15,.35,.6]});
  links.forEach(link=>{const section=$(link.dataset.nav);if(section)observer.observe(section);});
 }
}

// Filter module cards by their actual category.
function initModuleFilters(){
 const buttons=Array.from(document.querySelectorAll('[data-module-filter]')),cards=Array.from(document.querySelectorAll('[data-module]'));
 if(!buttons.length||!cards.length)return;
 buttons.forEach(button=>button.addEventListener('click',()=>{
  const filter=button.dataset.moduleFilter;
  buttons.forEach(item=>{const active=item===button;item.classList.toggle('is-active',active);item.setAttribute('aria-pressed',String(active));});
  cards.forEach((card,index)=>{
   const show=filter==='all'||card.dataset.module===filter;card.hidden=!show;card.classList.toggle('is-filtering-out',!show);
   if(show){card.style.animation='none';void card.offsetWidth;card.style.animation='moduleIn .55s cubic-bezier(.22,.72,.18,1) '+(index*45)+'ms both';}
  });
 }));
}

function initScrollChain(){
 const groups=document.querySelectorAll('.gallery-grid,.wallpaper-grid,.theme-gallery,.feature-detail-grid,.stats,.fast-points,.fast-visuals,.footer-grid,.footer-quick');
 groups.forEach(group=>{
  Array.from(group.children).forEach((child,index)=>{
   child.style.setProperty('--reveal-delay',Math.min(index,8)*95+'ms');
  });
 });
}





// Drive the red panel, its visible diagonal boundary and the FN badge together.
// The SVG line IS the red/dark dividing border (the rope); no independent string
// or CSS animation runs, so the logo can never lead or lag behind the panel.
function initHeroPanelLogo(){
 const hero=$('home');
 const panel=hero?.querySelector('.hero-red-panel');
 const edge=hero?.querySelector('#hero-panel-edge-line');
 const badge=hero?.querySelector('.hero-client-medallion');
 if(!hero||!panel||!edge||!badge)return;

 const reduce=window.matchMedia('(prefers-reduced-motion: reduce)').matches;
 const duration=9200;
 const yBadge=.82;
 let raf=0,started=performance.now(),visible=true;

 function ease(t){
  const x1=.68,y1=0,x2=.32,y2=1;
  const sample=(a,b,u)=>3*a*(1-u)*(1-u)*u+3*b*(1-u)*u*u+u*u*u;
  const derivative=(a,b,u)=>3*a*(1-u)*(1-u)+6*(b-a)*(1-u)*u+3*(1-b)*u*u;
  let u=t;
  for(let i=0;i<7;i++){
   const dx=sample(x1,x2,u)-t,d=derivative(x1,x2,u);
   if(Math.abs(dx)<1e-5||Math.abs(d)<1e-5)break;
   u=Math.max(0,Math.min(1,u-dx/d));
  }
  return sample(y1,y2,u);
 }

 function render(now){
  const phase=(now-started)%(duration*2);
  const leg=phase<=duration?phase/duration:1-(phase-duration)/duration;
  const p=reduce?0:ease(leg);

  // These are the exact top and bottom vertices of the panel's diagonal border.
  const edgeTop=26+50*p;
  const edgeBottom=10+79*p;
  const edgeAtLogo=edgeTop*(1-yBadge)+edgeBottom*yBadge;


  // Red fill and border use identical coordinates in this same animation frame.
  panel.style.clipPath='polygon(0 0, '+edgeTop.toFixed(3)+'% 0, '+edgeBottom.toFixed(3)+'% 100%, 0 100%)';
  edge.setAttribute('x1',edgeTop.toFixed(3));
  edge.setAttribute('y1','0');
  // End the visible string exactly at the FN badge; do not draw it below the logo.
  edge.setAttribute('x2',edgeAtLogo.toFixed(3));
  edge.setAttribute('y2',(yBadge*100).toFixed(3));
  badge.style.setProperty('left',edgeAtLogo.toFixed(3)+'%','important');
 }

 function tick(now){
  raf=0;
  if(!visible||document.hidden)return;
  render(now);
  raf=requestAnimationFrame(tick);
 }
 function start(){
  if(reduce){render(started);return;}
  if(!visible||document.hidden||raf)return;
  raf=requestAnimationFrame(tick);
 }
 function stop(){
  if(raf){cancelAnimationFrame(raf);raf=0;}
 }
 document.addEventListener('visibilitychange',()=>document.hidden?stop():start());
 if('IntersectionObserver'in window){
  const observer=new IntersectionObserver(entries=>{
   visible=entries.some(entry=>entry.isIntersecting);
   if(visible)start();else stop();
  },{threshold:0});
  observer.observe(hero);
 }
 render(started);
 start();
}

setupReveal();
initScrollChain();
initHeroSlides();
initHeroPanelLogo();
initFloatingDock();
initModuleFilters();
loadReleases();
