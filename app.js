// Search, list filters and "What makes it?". Pages read fine without it.
(function(){
var $=function(i){return document.getElementById(i)},side=$('side');
if(innerWidth>860)side.open=true;
matchMedia('(max-width:860px)').addEventListener('change',function(e){side.open=!e.matches});
var root=document.documentElement,th=$('theme'),sys=matchMedia('(prefers-color-scheme:dark)');
function dark(){return root.dataset.theme?root.dataset.theme==='dark':sys.matches}
function name(){th.textContent=dark()?'Light mode':'Dark mode'}
th.hidden=false;name();sys.addEventListener('change',name);
th.addEventListener('click',function(){root.dataset.theme=dark()?'light':'dark';try{localStorage.setItem('valier-theme',root.dataset.theme)}catch(e){}name()});
function row(url,title,kind){var a=document.createElement('a');a.href=url;a.textContent=title;var s=document.createElement('small');s.textContent=kind;a.appendChild(s);return a}
var q=$('q'),hits=$('hits'),at=-1;
function rank(e,s,w){var t=e[0].toLowerCase(),r=0;if(t===s)r=100;else if(t.indexOf(s)===0)r=80;else if((' '+t).indexOf(' '+s)>=0)r=60;else if(t.indexOf(s)>=0)r=45;
else{var all=t+' '+e[3];if(w.every(function(x){return all.indexOf(x)>=0}))r=30}
if(!r)return 0;return r+({Tutorial:6,Guide:5,'How-to':5,Multiblock:4,'Steam multiblock':4,'Single block':3}[e[2]]||0)-t.length/50}
function show(){var s=q.value.toLowerCase().trim(),w=s.split(/\s+/);hits.innerHTML='';at=-1;if(s.length<2){hits.hidden=true;return}
SEARCH.map(function(e){return[rank(e,s,w),e]}).filter(function(x){return x[0]>0}).sort(function(a,b){return b[0]-a[0]}).slice(0,14).forEach(function(x){hits.appendChild(row(x[1][1]+'.html',x[1][0],x[1][2]))});
if(!hits.children.length){var p=document.createElement('p');p.textContent='Nothing by that name. An item? Try "What makes it?"';hits.appendChild(p)}hits.hidden=false}
q.addEventListener('input',show);q.addEventListener('focus',show);
q.addEventListener('keydown',function(e){var a=hits.querySelectorAll('a');if(e.key==='Escape'){hits.hidden=true;return}
if(e.key==='Enter'&&a.length){location.href=a[Math.max(at,0)].href;return}
if(e.key!=='ArrowDown'&&e.key!=='ArrowUp'||!a.length)return;e.preventDefault();if(a[at])a[at].className='';at=(at+(e.key==='ArrowDown'?1:-1)+a.length)%a.length;a[at].className='on';a[at].scrollIntoView({block:'nearest'})});
document.addEventListener('click',function(e){if(!e.target.closest('.search'))hits.hidden=true});
document.addEventListener('keydown',function(e){if(e.key==='/'&&!/INPUT|TEXTAREA/.test(document.activeElement.tagName)){e.preventDefault();q.focus()}});
document.querySelectorAll('.filter').forEach(function(f){f.addEventListener('input',function(){var s=f.value.toLowerCase().trim();
document.querySelectorAll('table.list tbody tr,p.list>*').forEach(function(r){r.hidden=s&&r.textContent.toLowerCase().indexOf(s)<0;r.style.display=r.hidden?'none':''})})});
var f=$('find');if(f){var out=$('found'),names=null;f.addEventListener('input',function(){if(!names)names=Object.keys(PRODUCTS);var s=f.value.toLowerCase().trim();out.innerHTML='';if(s.length<3)return;
var r=names.filter(function(n){return n.toLowerCase().indexOf(s)>=0}).sort(function(a,b){return(a.toLowerCase()===s?-1:0)-(b.toLowerCase()===s?-1:0)||a.length-b.length||(a<b?-1:1)}),n=r.length;
var d=document.createElement('div');d.className='wide';var t=document.createElement('table');t.className='link';d.appendChild(t);
r.slice(0,40).forEach(function(k){var tr=t.insertRow(),c=tr.insertCell();c.textContent=k;c=tr.insertCell();PRODUCTS[k].forEach(function(i){var a=document.createElement('a');a.className='chip';a.style.paddingLeft='10px';a.href=MACHINES[i][1]+'.html';a.textContent=MACHINES[i][0];c.appendChild(a)})});
if(!n)out.textContent='None of our recipe machines makes that.';else{if(n>40){var p=document.createElement('p');p.className='dim';p.textContent=n+' things match. These are the first 40.';out.appendChild(p)}out.appendChild(d)}})}
})();
