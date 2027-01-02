const vm=require('vm'),fs=require('fs'),assert=require('assert');
const html=fs.readFileSync(require('path').join(__dirname,'Report.template.html'),'utf8');
const code=html.match(/<script>([\s\S]*?)<\/script>/)[1];
function element(tag='div'){return {tag,children:[],style:{},textContent:'',value:'',hidden:true,append(x){this.children.push(x);if(this.tag==='select'&&this.children.length===1)this.first=x},replaceChildren(){this.children=[]},addEventListener(){}}}
function test(data){
 const ids={data:element(),run:element('select'),metric:element('select')};
 for(const id of ['baselineStatus','empty','dashboard','context','compat','cards','rows','samples','setup','historyNote','history'])ids[id]=element();
 ids.data.textContent=JSON.stringify(data);
 const doc={getElementById:id=>ids[id],createElement:tag=>{let e=element(tag);if(tag==='option')Object.defineProperty(e,'value',{set(v){this._value=v;for(const select of [ids.run,ids.metric])if(select.first===this)select.value=v},get(){return this._value}});return e}};
 const context={document:doc,Intl,Date,Number,Math,Map,String};vm.createContext(context);vm.runInContext(code,context);
 return {ids,context};
}
const empty=test({runs:[],baseline:null});assert.equal(empty.ids.empty.hidden,false);
const device={model:'Fixture',android:'15',sdk:'35',build:'fixture',size:'1080x2400',density:'420'};
const settings={protocol:'1.0',iterations:3,settleSeconds:5,backgroundSeconds:5,network:'online',profile:'unlocked',scroll:false,debuggable:false};
const run=(id,version,versionCode,median,settingsOverride={})=>({id,version,versionCode,startedUtc:'2026-12-31T12:'+String(versionCode-36).padStart(2,'0')+':00Z',device,settings:{...settings,...settingsOverride},metrics:{coldMs:{median,count:3,p90:median,samples:[median,median,median]}},notes:[]});
const historical=run('old','0.33',36,130), baseline=run('base','0.46',49,100), next=run('next','0.47',50,80), other=run('other','0.48',51,50,{network:'offline'});
let t=test({runs:[baseline,next],baseline});
assert.equal(t.ids.dashboard.hidden,false);
assert.equal(t.ids.rows.children[0].children[4].textContent,'−20 %');
assert.equal(t.ids.rows.children[0].children[4].className,'good');
assert.equal(t.ids.rows.children[1].children[1].textContent,'—');
assert.equal(t.ids.history.children.length,2);
t=test({runs:[baseline,next,other],baseline});
assert.match(t.ids.compat.textContent,/annet testoppsett/);
assert.equal(t.ids.rows.children[0].children[4].textContent,'—');
t=test({runs:[historical,baseline,next],baseline,historicalBaseline:historical});
assert.equal(t.ids.history.children.length,3);
assert.match(t.ids.baselineStatus.textContent,/v0\.46/);
t=test({runs:[historical,next],baseline:null,historicalBaseline:historical});
assert.match(t.ids.compat.textContent,/v0\.46/);
assert.equal(t.ids.rows.children[0].children[4].textContent,'—');
console.log('Report runtime smoke checks passed (synthetic fixture only).');
