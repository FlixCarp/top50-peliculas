/* ---------- Solo en la app: lista y vistas. Este código va dentro del de la web. ---------- */
document.head.insertAdjacentHTML('beforeend',`<style>
header{gap:6px;padding-inline:12px}header strong{font-size:22px}header button{padding:10px 12px;font-size:15px}
[data-v][aria-pressed=true]{background:var(--ink)!important;color:#15111d!important}
.film .row [data-v]{flex-basis:100%}
.film.ya .n::after{content:"Vista";font:600 15px/1 Figtree,sans-serif;letter-spacing:0;color:#15111d;background:var(--a);border-radius:20px;padding:6px 12px;margin-left:14px;vertical-align:middle;position:relative;top:-.35em}
#lst{width:100vw;height:100dvh;margin:0;overflow:auto;overscroll-behavior:contain}
#lst .top{position:sticky;top:-20px;background:#1d1826;z-index:2;padding:20px 0 8px;margin-top:-20px}
#pr{height:8px;border-radius:8px;background:rgba(255,255,255,.16);overflow:hidden;margin:4px 0 14px}#pr i{display:block;height:100%;background:var(--hot);border-radius:8px}
#fl{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;margin:0}#fl button{padding:8px 4px}
#ul{list-style:none;margin:0;padding:0}#ul li{display:grid;grid-template-columns:minmax(0,1fr) auto;align-items:center;gap:8px;border-top:1px solid rgba(255,255,255,.14)}
#ul a{display:grid;grid-template-columns:48px minmax(0,1fr);gap:8px;align-items:center;padding:10px 0;color:inherit;text-decoration:none}
#ul b{font:900 32px/1 var(--t)}#ul small{display:block;color:var(--soft);font-size:14px}#ul .ok span>span{opacity:.62}
#ul button{width:48px;height:48px;padding:0;border-radius:50%;background:none}#ul button::before{content:"";width:28px;height:28px;border-radius:50%;border:2px solid #b9aeb8;display:grid;place-items:center;font:700 17px/1 system-ui}
#ul .ok button::before{content:"✓";background:#5fd08a;border-color:#5fd08a;color:#08240f}
#ul em{font-style:normal;font-size:13px;color:#1a1026;background:#ffe9cf;border-radius:4px;padding:1px 6px;margin-left:6px;white-space:nowrap}
#vacia{padding:28px 0;color:var(--soft)}
</style>`);
// Dos plataformas como mucho, las mejores: las elige la app con su jerarquía
const B=JSON.parse(App.botones());
for(const f of F){const s=$('p-'+f.r),o=[...s.querySelectorAll('.of')];if(B[f.r-1].length)o[0].innerHTML=links(B[f.r-1]);o.slice(1).forEach(x=>x.remove())}
let vistas=new Set(JSON.parse(App.vistas()).map(Number)),ver='todas';
const bl=document.createElement('button');bl.textContent='Lista';$('openIdx').before(bl);
document.body.insertAdjacentHTML('beforeend',`<dialog id="lst" aria-labelledby="lh"><div class="top"><div class="row"><h2 id="lh"></h2><button data-x>Cerrar</button></div><div id="pr" aria-hidden="true"><i></i></div><div id="fl"><button data-f="todas"></button><button data-f="no"></button><button data-f="si"></button></div></div><ul id="ul"></ul></dialog>`);
const donde=f=>{const b=B[f.r-1],i=b.filter(inc),m=i.length?i:b,n=[...new Set(m.map(p=>p[0]))].join(', ');return !m.length?f.c||'Sin plataforma':m.some(inc)?n:m.every(p=>/^Compra/.test(p[1]))?'Compra: '+n:'Alquiler: '+n};
function pintaLista(){const s=F[hoy()].r,v=vistas.size;$('lh').textContent=v===50?'Las has visto todas':`${v} de 50 vistas`;$('pr').firstChild.style.width=v*2+'%';
for(const b of $('fl').children){b.textContent={todas:'Todas 50',no:'Por ver '+(50-v),si:'Vistas '+v}[b.dataset.f];b.setAttribute('aria-pressed',b.dataset.f===ver)}
const l=F.filter(f=>ver==='todas'||vistas.has(f.r)===(ver==='si'));
$('ul').innerHTML=l.map(f=>{const y=vistas.has(f.r);return `<li class="${y?'ok':''}"><a href="#p-${f.r}"><b style="color:${A(f.r-1)}">${f.r}</b><span><span>${esc(f.t)}</span>${f.r===s?'<em>Esta semana</em>':''}<small>${esc(donde(f))}</small></span></a><button data-v="${f.r}" aria-pressed="${y}" aria-label="${esc(f.t)}: vista" style="background:none!important"></button></li>`}).join('')||`<li id="vacia">${ver==='si'?'Aún no has marcado ninguna.':'No te queda ninguna por ver.'}</li>`}
function pintaVistas(){for(const f of F){const s=$('p-'+f.r),y=vistas.has(f.r);s.classList.toggle('ya',y);let b=s.querySelector('[data-v]');if(!b){b=document.createElement('button');b.dataset.v=f.r;s.querySelector('.tx>.row').append(b)}b.textContent=y?'✓ Vista':'Marcar como vista';b.setAttribute('aria-pressed',y)}}
addEventListener('click',e=>{const b=e.target.closest&&e.target.closest('button[data-v]');if(!b)return;const r=+b.dataset.v,y=!vistas.has(r);y?vistas.add(r):vistas.delete(r);App.vista(r,y);pintaVistas();if($('lst').open){const p=$('lst').scrollTop;pintaLista();$('lst').scrollTop=p}});
bl.onclick=()=>{pintaLista();$('lst').showModal();$('lst').scrollTop=0};
$('fl').onclick=e=>{const b=e.target.closest('button');if(b){ver=b.dataset.f;pintaLista();$('lst').scrollTop=0}};
$('ul').addEventListener('click',e=>{const a=e.target.closest('a');if(a){e.preventDefault();irA(+a.hash.slice(3))}});
$('lst').addEventListener('click',e=>{if(e.target.closest('[data-x]'))$('lst').close()});
window.irA=r=>{if(!F[r-1])return;$('lst').close();if($('p-'+r).hidden)apply(F);jump(r)};
window.refrescar=()=>{vistas=new Set(JSON.parse(App.vistas()).map(Number));pintaVistas();if($('lst').open)pintaLista();dia()};
window.atras=()=>{const d=[...document.querySelectorAll('dialog')].find(x=>x.open);if(d){d.close();return true}const o=document.querySelector('.film.open');if(o){o.querySelector('[data-more]').click();return true}return false};
pintaVistas();
