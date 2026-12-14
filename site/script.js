const OWNER='rtxfahim';
const REPO='FN-Launcher';
const API='https://api.github.com/repos/'+OWNER+'/'+REPO+'/releases/latest';
const RELEASES='https://github.com/'+OWNER+'/'+REPO+'/releases';
const $=id=>document.getElementById(id);
$('year').textContent=new Date().getFullYear();
function formatDate(v){if(!v)return 'DATE NOT PROVIDED';return new Date(v).toLocaleDateString(undefined,{year:'numeric',month:'short',day:'numeric'}).toUpperCase()}
function sizeText(n){if(!Number.isFinite(n)||n<=0)return 'SIZE N/A';const m=n/1048576;return m>=1024?(m/1024).toFixed(2)+' GB':m.toFixed(1)+' MB'}
function fallback(msg){
 $('hero-version').textContent='FN LAUNCHER · ANDROID';
 $('updates-version').textContent='new';
 $('release-date').textContent='NO PUBLIC RELEASE FOUND';
 $('release-tag').textContent='LATEST';
 $('release-name-text').textContent='The next release will appear here';
 const p=document.createElement('p');p.textContent=msg;$('release-notes').replaceChildren(p);
 $('download-version').textContent='LATEST OFFICIAL RELEASE';
 const a=document.createElement('a');a.href=RELEASES;a.target='_blank';a.rel='noopener';a.textContent='OPEN ALL GITHUB RELEASES ↗';$('download-assets').replaceChildren(a);
}
function renderNotes(body){
 const root=$('release-notes');root.replaceChildren();
 const lines=(body||'').split(/\r?\n/).map(s=>s.trim()).filter(Boolean);
 const bullets=lines.filter(s=>/^([-*•]|\d+[.)])\s+/.test(s)).slice(0,5);
 if(bullets.length){const ul=document.createElement('ul');bullets.forEach(line=>{const li=document.createElement('li');li.textContent=line.replace(/^([-*•]|\d+[.)])\s+/,'').replace(/\*\*/g,'');ul.append(li)});root.append(ul)}
 else{const p=document.createElement('p');p.textContent=(body||'No release notes were added for this version.').trim().slice(0,900);root.append(p)}
}
async function loadRelease(){
 try{
  const res=await fetch(API,{headers:{Accept:'application/vnd.github+json'},cache:'no-store'});
  if(res.status===404){fallback('The version, release notes and APK links will appear here once the first public release is published.');return}
  if(!res.ok)throw new Error('GitHub returned '+res.status);
  const rel=await res.json(),version=rel.tag_name||rel.name||'Latest release';
  const apks=(rel.assets||[]).filter(a=>/\.apk$/i.test(a.name));
  $('hero-version').textContent='FN LAUNCHER · '+version.toUpperCase();
  $('updates-version').textContent=version;
  $('release-date').textContent='PUBLISHED '+formatDate(rel.published_at);
  $('release-tag').textContent=version.toUpperCase();
  $('release-name-text').textContent=rel.name||'FN Launcher '+version;
  $('release-build').textContent='OFFICIAL FN LAUNCHER RELEASE · '+version.toUpperCase();
  $('release-page').href=rel.html_url||RELEASES;
  $('download-version').textContent='LATEST OFFICIAL RELEASE · '+version.toUpperCase();
  renderNotes(rel.body||'');
  if(apks.length){
   $('hero-download').href=apks[0].browser_download_url;
   $('download-button').href=apks[0].browser_download_url;
   $('hero-size').textContent=sizeText(apks[0].size);
   const links=apks.map(asset=>{const a=document.createElement('a');a.href=asset.browser_download_url;a.target='_blank';a.rel='noopener';a.textContent=asset.name+' · '+sizeText(asset.size)+' ↗';return a});
   $('download-assets').replaceChildren(...links);
  }else{
   $('hero-download').href=rel.html_url||RELEASES;
   $('download-button').href=rel.html_url||RELEASES;
   $('hero-size').textContent='';
   const a=document.createElement('a');a.href=rel.html_url||RELEASES;a.target='_blank';a.rel='noopener';a.textContent='NO APK ATTACHED · OPEN RELEASE ↗';$('download-assets').replaceChildren(a);
  }
 }catch(err){fallback('Release information could not be loaded right now. Open the official GitHub Releases page to check the newest version.');$('release-date').textContent='GITHUB CONNECTION UNAVAILABLE';console.error('FN Launcher release lookup failed:',err)}
}
loadRelease();
const menu=$('menu'),nav=$('nav');
menu.addEventListener('click',()=>{const open=nav.classList.toggle('open');menu.setAttribute('aria-expanded',String(open));menu.setAttribute('aria-label',open?'Close menu':'Open menu')});
nav.querySelectorAll('a').forEach(a=>a.addEventListener('click',()=>{nav.classList.remove('open');menu.setAttribute('aria-expanded','false')}));
