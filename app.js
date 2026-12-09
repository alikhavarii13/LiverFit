const $=s=>document.querySelector(s), $$=s=>[...document.querySelectorAll(s)];
const key='liverfit-v1'; let db=JSON.parse(localStorage.getItem(key)||'{"weights":[],"water":0,"checks":{} }');
const today=new Date().toISOString().slice(0,10); $('#dateLine').textContent=new Intl.DateTimeFormat('fa-IR',{dateStyle:'full'}).format(new Date());
function save(){localStorage.setItem(key,JSON.stringify(db))}
function render(){ $('#weightTop').textContent=(db.weights.at(-1)?.value||115)+' kg';$('#waterCount').textContent=`${db.water||0} لیوان ثبت‌شده`;
$$('[data-task]').forEach(x=>x.checked=!!db.checks[`${today}-${x.dataset.task}`]);
$('#weightHistory').innerHTML=db.weights.length?db.weights.slice().reverse().map(w=>`${w.date} — <b>${w.value} کیلوگرم</b>`).join('<br>'):'هنوز وزنی ثبت نشده است.'}
$$('nav button').forEach(b=>b.onclick=()=>{$$('nav button').forEach(x=>x.classList.toggle('active',x===b));['today','weight','habits','about'].forEach(t=>$('#'+t).classList.toggle('hidden',t!==b.dataset.tab))});
$$('[data-task]').forEach(x=>x.onchange=()=>{db.checks[`${today}-${x.dataset.task}`]=x.checked;save()});
$('#saveWeight').onclick=()=>{let v=Number($('#weightInput').value);if(!v||v<35||v>300){$('#weightMsg').textContent='وزن معتبر وارد کن.';return}db.weights.push({date:today,value:v});save();render();$('#weightMsg').textContent='وزن ذخیره شد.';$('#weightInput').value=''};
$('#water').onclick=()=>{db.water=(db.water||0)+1;save();render()};
render();
if('serviceWorker'in navigator)window.addEventListener('load',()=>navigator.serviceWorker.register('./sw.js'));
