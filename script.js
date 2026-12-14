const OWNER='rtxfahim';
const REPO='FN-Launcher';
const API='https://api.github.com/repos/'+OWNER+'/'+REPO+'/releases?per_page=30';
const RELEASES='https://github.com/'+OWNER+'/'+REPO+'/releases';
const LATEST_RELEASE='https://github.com/rtxfahim/FN-Launcher/releases/tag/v1.0.6?utm_source=chatgpt.com';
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
function isNoRuntime(asset){return /noruntime|no[-_ ]?runtime/i.test(asset.name);}
function architecture(asset){
 const name=asset.name.toLowerCase();
 if(/arm64-v8a|aarch64|arm64/.test(name))return '64-bit ARM (ARM64)';
 if(/armeabi-v7a|armv7/.test(name))return '32-bit ARM (ARMv7)';
 if(/universal|nightly/.test(name))return 'Universal · 64-bit + 32-bit';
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
  if(/nightly/.test(name))return 2;
  if(/armeabi-v7a|armv7/.test(name))return 3;
  return 4;
 };
 return candidates.slice().sort((a,b)=>score(a)-score(b))[0]||apks[0];
}
function setDirectDownload(anchor,asset){
 const url=asset&&asset.browser_download_url;
 if(!url||!/^https:\/\/github\.com\/rtxfahim\/FN-Launcher\/releases\/download\//i.test(url)){
  anchor.href=LATEST_RELEASE;anchor.removeAttribute('download');anchor.target='_blank';anchor.rel='noopener';return;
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
 badge.textContent=recommended?(release.prerelease?'BEST AVAILABLE PREVIEW':'RECOMMENDED'):(release.prerelease?'PREVIEW OPTION':'ALTERNATIVE BUILD');
 const title=document.createElement('strong');
 title.className='option-title';
 title.textContent=architecture(asset)+(isNoRuntime(asset)?' · No-runtime':' · Full');
 const detail=document.createElement('small');
 detail.className='option-detail';
 const name=asset.name.toLowerCase();
 let description=isNoRuntime(asset)?'Downloads the Java runtime when it is needed.':'Includes the launcher runtime.';
 if(/arm64-v8a|aarch64|arm64/.test(name))description='Recommended for most modern Android phones. '+description;
 else if(/armeabi-v7a|armv7/.test(name))description='For devices using 32-bit ARM. '+description;
 else if(/universal|nightly/.test(name))description='One APK for supported 64-bit and 32-bit ARM devices. '+description;
 if(release.prerelease)description+=' Preview build; it installs separately from the stable app.';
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
function updateProjectStats(releases){
 const total=(releases||[]).reduce((sum,release)=>sum+(release.assets||[]).reduce((n,asset)=>n+(Number(asset.download_count)||0),0),0);
 const downloads=$('project-downloads');
 if(downloads)downloads.textContent=total.toLocaleString();
 const latest=(releases||[]).filter(r=>!r.draft).slice().sort((a,b)=>new Date(b.published_at||b.created_at||0)-new Date(a.published_at||a.created_at||0))[0];
 if(latest){
  $('project-latest').textContent=latest.tag_name||latest.name||'LATEST';
  $('project-date').textContent=formatDate(latest.published_at);
 }
}
function keepFallbackDownload(message){
 $('download-status').textContent=message;
 $('download-version').textContent='OFFICIAL STABLE RELEASE';
 $('download-hint').textContent='Open the official GitHub release page, choose the stable APK, then open the downloaded file and tap Install.';
 $('hero-release-state').textContent='The official stable release page is ready. Nightly testing builds are never used as the public download fallback.';
 $('hero-size').textContent='OFFICIAL RELEASE';
 $('download-size').textContent='OFFICIAL RELEASE';
 $('hero-download').href='#install';
 $('hero-download').removeAttribute('target');
 $('download-button').href=LATEST_RELEASE;
 $('download-button').removeAttribute('download');
 $('download-button').target='_blank';
 $('download-button').rel='noopener';
 $('hero-download').querySelector('[data-download-label]').textContent='GET DOWNLOAD LAUNCHER';
 $('download-button').querySelector('[data-download-label]').textContent='VIEW RELEASES PAGE ↗';
}
async function loadReleases(){
 try{
  const response=await fetch(API,{headers:{Accept:'application/vnd.github+json'},cache:'no-store'});
  if(!response.ok)throw new Error('GitHub release API returned '+response.status);
  const data=await response.json();
  const releases=(Array.isArray(data)?data:[]).filter(release=>!release.draft);
  updateProjectStats(releases);
  if(!releases.length){keepFallbackDownload('No official stable release could be read right now. Use the official GitHub releases page to view published versions.');return;}
  const ordered=releases.slice().sort((a,b)=>new Date(b.published_at||b.created_at||0)-new Date(a.published_at||a.created_at||0));
  const stable=ordered.filter(isStableRelease);
  const release=stable[0];
  if(!release){keepFallbackDownload('No official stable release is currently available. Nightly/test builds are intentionally excluded from public downloads.');return;}
  const apks=deduplicateApks(release.assets||[]);
  const version=release.tag_name||release.name||'Latest build';
  const preview=false;
  if(!apks.length){keepFallbackDownload('The latest stable release has no APK asset attached. Open the official release page for details.');return;}
  const recommended=renderOptions(apks,release);
  const direct=preview?'AVAILABLE PREVIEW · ':'LATEST STABLE · ';
  $('download-version').textContent=direct+version.toUpperCase();
  $('hero-version').textContent='FN LAUNCHER · '+(preview?'NIGHTLY PREVIEW':version.toUpperCase());
  $('hero-size').textContent=sizeText(recommended.size);
  $('hero-download').href='#install';
  $('hero-download').removeAttribute('target');
  $('hero-download').removeAttribute('download');
  $('download-button').href=LATEST_RELEASE;
  $('download-button').removeAttribute('download');
  $('download-button').target='_blank';
  $('download-button').rel='noopener';
  $('hero-download').querySelector('[data-download-label]').textContent='GET DOWNLOAD LAUNCHER';
  $('download-button').querySelector('[data-download-label]').textContent='VIEW RELEASES PAGE ↗';
  $('download-size').textContent=sizeText(recommended.size);
  if(preview){
   $('download-status').textContent='Only the Nightly preview APK is currently published. It is a separate testing app and does not replace the public stable package.';
   $('download-hint').textContent='Preview package: file.fnlaunchr.top.debug. It installs separately; Android will ask you to confirm installation.';
   $('hero-release-state').textContent='Preview build available now · stable release will take priority when published.';
  }else{
   $('download-status').textContent='Stable release '+version+' is available. The recommended compatible APK is highlighted below.';
   $('download-hint').textContent='APK size: '+sizeText(recommended.size)+'. After download, open the APK file and tap Install in Android.';
   $('hero-release-state').textContent='Stable release available · recommended build selected automatically.';
  }
 }catch(error){
  keepFallbackDownload('Could not refresh GitHub release details. Open the official stable releases page; no Nightly test APK will be downloaded.');
  console.error('FN Launcher release lookup failed:',error);
 }
}
function setupReveal(){
 if(window.matchMedia('(prefers-reduced-motion: reduce)').matches||!('IntersectionObserver'in window))return;
 const observer=new IntersectionObserver(entries=>{
  entries.forEach(entry=>{
   if(entry.isIntersecting){entry.target.classList.add('is-visible');observer.unobserve(entry.target);}
  });
 },{threshold:.1,rootMargin:'0px 0px -24px 0px'});
 document.querySelectorAll('.hero-copy,.hero-visual,.stats>div,.gallery-card,.fast-panel,.wallpaper-card,.changelog,.theme-gallery article,.feature-detail-grid article,.team-person,.project-card,.download-box,.download-option').forEach((element,index)=>{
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
setupReveal();
loadReleases();
