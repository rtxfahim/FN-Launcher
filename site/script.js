const OWNER='rtxfahim';
const REPO='FN-Launcher';
const API=\`https://api.github.com/repos/\${OWNER}/\${REPO}/releases?per_page=10\`;
const RELEASES=\`https://github.com/\${OWNER}/\${REPO}/releases\`;
const $=id=>document.getElementById(id);
$('year').textContent=new Date().getFullYear();
function sizeText(n){if(!Number.isFinite(n)||n<=0)return 'SIZE N/A';const m=n/1048576;return m>=1024?(m/1024).toFixed(2)+' GB':m.toFixed(1)+' MB'}
function formatDate(v){if(!v)return 'DATE NOT PROVIDED';return new Date(v).toLocaleDateString(undefined,{year:'numeric',month:'short',day:'numeric'}).toUpperCase()}
function isNoRuntime(a){return /noruntime|no[-_ ]?runtime/i.test(a.name)}
function arch(a){const n=a.name.toLowerCase();if(/arm64-v8a|aarch64/.test(n))return '64-bit ARM';if(/armeabi-v7a|arm32/.test(n))return '32-bit ARM';if(/universal|nightly/.test(n))return 'Universal · 64-bit + 32-bit';return 'Universal build'}
function uniqueApks(assets){
 const map=new Map();
 (assets||[]).filter(a=>/\.apk$/i.test(a.name)).forEach(a=>{
  const normalized=a.name.replace(/-[0-9a-f]{7,}(?=\.apk$)/i,'');
  const key=a.digest||(normalized.toLowerCase()+':'+a.size);
  const old=map.get(key),stamped=/-[0-9a-f]{7,}\.apk$/i.test(a.name),oldStamped=old&&/-[0-9a-f]{7,}\.apk$/i.test(old.name);
  if(!old||(oldStamped&&!stamped))map.set(key,a);
 });
 return [...map.values()];
}
function choose(apks){
 const full=apks.filter(a=>!isNoRuntime(a)),pool=full.length?full:apks;
 const score=a=>{const n=a.name.toLowerCase();if(/arm64-v8a|aarch64/.test(n))return 0;if(/universal|nightly/.test(n)||!/armeabi-v7a|arm32/.test(n))return 1;if(/armeabi-v7a|arm32/.test(n))return 2;return 3};
 return pool.slice().sort((a,b)=>score(a)-score(b))[0]||apks[0];
}
function directLink(el,a){
 const url=a&&a.browser_download_url;
 if(!url||!/^https:\/\/github\.com\/rtxfahim\/FN-Launcher\/releases\/download\//i.test(url)){el.href='#download-assets';el.removeAttribute('download');return}
 el.href=url;el.setAttribute('download','');el.removeAttribute('target');el.rel='noopener';
}
function renderNotes(body){
 const root=$('release-notes');root.replaceChildren();
 const lines=(body||'').split(/\r?\n/).map(x=>x.trim()).filter(Boolean);
 const bullets=lines.filter(x=>/^([-*•]|\d+[.)])\s+/.test(x)).slice(0,5);
 if(bullets.length){const ul=document.createElement('ul');bullets.forEach(line=>{const li=document.createElement('li');li.textContent=line.replace(/^([-*•]|\d+[.)])\s+/,'').replace(/\*\*/g,'').slice(0,300);ul.append(li)});root.append(ul)}
 else{const p=document.createElement('p');p.textContent=(body||'No release notes were added.').trim().slice(0,900);root.append(p)}
}
function fallback(message){
 $('hero-version').textContent='FN LAUNCHER · ANDROID';$('updates-version').textContent='new';$('release-date').textContent='RELEASE CHECK UNAVAILABLE';$('release-tag').textContent='LATEST';$('release-name-text').textContent='Official release information';
 const p=document.createElement('p');p.textContent=message;$('release-notes').replaceChildren(p);
 $('download-version').textContent='OFFICIAL BUILDS';$('download-hint').textContent='Open the official releases list if the release service is temporarily unavailable.';
 const a=document.createElement('a');a.className='download-option';a.href=RELEASES;a.textContent='OPEN OFFICIAL RELEASES ↗';$('download-assets').replaceChildren(a);
 $('hero-download').href=RELEASES;$('download-button').href=RELEASES;
}
function reveal(el,i){
 if(window.matchMedia('(prefers-reduced-motion: reduce)').matches||!('IntersectionObserver'in window))return;
 if(!window.fnRevealObserver)window.fnRevealObserver=new IntersectionObserver(entries=>entries.forEach(e=>{if(e.isIntersecting){e.target.classList.add('is-visible');window.fnRevealObserver.unobserve(e.target)}}),{threshold:.12,rootMargin:'0px 0px -28px 0px'});
 el.classList.add('reveal');el.style.setProperty('--reveal-delay',(i%4)*55+'ms');window.fnRevealObserver.observe(el);
}
function renderOptions(apks,release){
 const root=$('download-assets');root.replaceChildren();const best=choose(apks);
 apks.forEach((a,i)=>{
  const primary=a.name===best.name,card=document.createElement('a');card.className='download-option'+(primary?' recommended':'');directLink(card,a);card.setAttribute('aria-label','Download '+a.name);
  const badge=document.createElement('span');badge.className='option-badge';badge.textContent=primary?'RECOMMENDED':(release.prerelease?'PREVIEW OPTION':'ALTERNATIVE BUILD');
  const title=document.createElement('strong');title.className='option-title';title.textContent=arch(a)+(isNoRuntime(a)?' · No-runtime':' · Full');
  const detail=document.createElement('small');detail.className='option-detail';const n=a.name.toLowerCase();let desc=isNoRuntime(a)?'No-runtime variant.':'Full launcher build.';
  if(/arm64-v8a|aarch64/.test(n))desc='Recommended for most modern Android phones. '+desc;
  else if(/armeabi-v7a|arm32/.test(n))desc='For Android devices using 32-bit ARM. '+desc;
  else if(/universal|nightly/.test(n))desc='One APK for supported 64-bit and 32-bit ARM devices. '+(release.prerelease?'Preview build.':desc);
  detail.textContent=a.name+' · '+sizeText(a.size)+'. '+desc;
  const action=document.createElement('span');action.className='option-download';const t=document.createElement('span');t.textContent='DOWNLOAD APK';const arrow=document.createElement('span');arrow.setAttribute('aria-hidden','true');arrow.textContent='↓';action.append(t,arrow);
  card.append(badge,title,detail,action);root.append(card);reveal(card,i);
 });
 return best;
}
async function loadRelease(){
 try{
  const res=await fetch(API,{headers:{Accept:'application/vnd.github+json'},cache:'no-store'});if(!res.ok)throw Error('GitHub returned '+res.status);
  const all=await res.json(),releases=(Array.isArray(all)?all:[]).filter(r=>!r.draft);
  if(!releases.length){fallback('No published FN Launcher APK release is available yet.');return}
  const ordered=releases.slice().sort((a,b)=>new Date(b.published_at||b.created_at||0)-new Date(a.published_at||a.created_at||0));
  const stable=ordered.filter(r=>!r.prerelease),rel=stable[0]||ordered[0],apks=uniqueApks(rel.assets||[]),version=rel.tag_name||rel.name||'Latest release',preview=Boolean(rel.prerelease);
  $('hero-version').textContent='FN LAUNCHER · '+(preview?'NIGHTLY PREVIEW':version.toUpperCase());
  $('updates-version').textContent=version;$('release-date').textContent=(preview?'PREVIEW · ':'PUBLISHED ')+formatDate(rel.published_at);
  $('release-tag').textContent=version.toUpperCase();$('release-name-text').textContent=rel.name||'FN Launcher '+version;$('release-build').textContent=(preview?'PREVIEW BUILD · ':'OFFICIAL STABLE BUILD · ')+version.toUpperCase();
  $('release-page').href=rel.html_url||RELEASES;$('download-version').textContent=(preview?'LATEST PREVIEW · ':'LATEST STABLE · ')+version.toUpperCase();
  $('download-hint').textContent=preview?'Preview build: this Nightly installs separately and does not change the public launcher’s app data. Android will ask you to confirm installation.':'The APK downloads directly from this page. Android will ask you to confirm installation.';
  renderNotes(rel.body||'');
  if(!apks.length){fallback('The newest available release does not have an APK attached yet. Open the official releases list to check other builds.');$('release-name-text').textContent=rel.name||version;return}
  const best=renderOptions(apks,rel);directLink($('hero-download'),best);directLink($('download-button'),best);
  $('hero-size').textContent=sizeText(best.size);$('hero-download').childNodes[0].textContent='DOWNLOAD RECOMMENDED APK ';$('download-button').textContent='DOWNLOAD RECOMMENDED APK ↓';
 }catch(err){fallback('Release information could not be loaded right now. You can still open the official releases list.');$('release-date').textContent='GITHUB CONNECTION UNAVAILABLE';console.error('FN Launcher release lookup failed:',err)}
}
document.querySelectorAll('.hero-copy,.hero-visual,.stats>div,.section-heading,.features article,.gallery-grid article,.release,.download-box,.team-grid article,.trust article,.faq-list details').forEach(reveal);
const menu=$('menu'),nav=$('nav');
menu.addEventListener('click',()=>{const open=nav.classList.toggle('open');menu.setAttribute('aria-expanded',String(open));menu.setAttribute('aria-label',open?'Close menu':'Open menu')});
nav.querySelectorAll('a').forEach(a=>a.addEventListener('click',()=>{nav.classList.remove('open');menu.setAttribute('aria-expanded','false')}));
loadRelease();
