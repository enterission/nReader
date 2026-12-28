const fs=require('fs'),vm=require('vm'),assert=require('assert');
const path=require('path');
const html=fs.readFileSync(path.join(__dirname,'../local-test/live.html'),'utf8');

// Cover metadata is part of a fixed, clipped media frame — never a caption row.
assert(html.includes('.grid .card{position:relative;width:100%;align-self:start;aspect-ratio:7/10;overflow:hidden'));
assert(html.includes('.grid .card>.cover{position:absolute;inset:0;width:100%;height:100%'));
assert(html.includes('.grid .card>.cover>.cover-title{position:absolute;inset:auto 0 0 0;'));
assert(html.includes('background:rgba(0,0,0,.66)'));
assert(html.includes('.grid .card>.cover.title-visible>.read-overlay{bottom:20px}'));
assert(html.includes('.grid.compact .card>.cover.title-visible>.read-overlay{bottom:16px}'));
const script=html.split('<script>')[1].split('</script>')[0].replace(/browse\(\);\s*$/,'');
const elements=new Map(),storage=new Map(),handlers={};
const viewport={scrollY:0,scrollTo(x,y){this.scrollY=y}};
const doc={querySelector(sel){if(!elements.has(sel))elements.set(sel,{innerHTML:'',textContent:'',className:'',classList:{toggle(){}},addEventListener(){},focus(){},blur(){}});return elements.get(sel)},querySelectorAll(){return []},addEventListener(type,fn){(handlers[type]??=[]).push(fn)}};
const ctx={URL,document:doc,window:viewport,localStorage:{getItem:k=>storage.get(k)||null,setItem:(k,v)=>storage.set(k,v)},setTimeout,clearTimeout,console,assert,handlers,URLSearchParams};
assert(html.includes("max-width:390px"));assert(!html.includes("max-width:520px"));
assert(html.includes("overflow-x:auto;overflow-y:hidden"));
vm.createContext(ctx);
const result=vm.runInContext(script+String.raw`
assert.equal(Object.values(feedTabs).join("|"),"Today|Week|Month|All time|Latest");
assert.equal(feeds.weekly,"Weekly");assert.equal(feeds.monthly,"Monthly");
assert.equal(Object.keys(navIcons).join(","),"Home,Tags,Favorites,History");
assert(!nav().includes('data-tab="Search"'));
assert.equal(pagePresets.map(p=>p[2]).join("|"),"Any|0–50|0–100|100+");
S.query="fantasy";S.language="english";S.min=10;S.max=50;
assert.equal(effectiveQuery(),"fantasy language:english pages:>=10 pages:<=50");
S.language="all";S.min=0;S.max=1000;assert.equal(effectiveQuery(),"fantasy");
S.hideCompleted=true;S.positions["1"]=49;
assert(!visibleSearch({id:1,num_pages:50}));assert(visibleSearch({id:2,num_pages:50}));
S.max=49;assert(!visibleSearch({id:2,num_pages:50}));
draftLanguage="english";const markup=filterMarkup();
assert(markup.includes('aria-label="Minimum pages"'));
assert(markup.indexOf("range-presets")<markup.indexOf("range-row"));
assert(markup.includes('data-language="english"'));
assert(!markup.includes('id="language"'));
S.tab="Search";S.searchSnapshot={tab:"Home",y:420,items:[{id:1,num_pages:20}],page:3,pages:5,tagResults:[],error:"",loading:false,blocked:JSON.stringify(S.blockedTags)};
closeSearch();assert.equal(S.tab,"Home");assert.equal(S.page,3);assert.equal(S.items.length,1);assert.equal(window.scrollY,420);
// v0.8: mock actual calls, pagination, prefix letter selection and debounced typing.
(async()=>{
 const calls=[];api=async(path,params)=>{calls.push({path,params:{...params}});const n=Number(params.page);return {result:[{id:n,name:params.q?params.q+"tasy":n===1?"adventure":"fantasy",type:"tag",count:2}],num_pages:params.q?1:3,prefix_limited:false}};
 S.tab="Tags";S.browseAll=true;S.tagQuery="";S.tagLetter="All";S.tagSort="name";await tags();
 assert.equal(calls[0].params.sort,"name");assert.equal(calls[0].params.page,1);assert(canLoadTags());await tags(true);assert.equal(calls[1].params.page,2);assert.equal(S.tagResults.length,2);
 S.tagLetter="F";assert.equal(effectiveTagPrefix(),"f");await tags();assert.equal(calls[2].params.q,"f");assert(!canLoadTags());
 S.tagLetter="All";const before=calls.length;
 scheduleTagSearch("f");scheduleTagSearch("fa");scheduleTagSearch("fan");
 await new Promise(r=>setTimeout(r,425));assert.equal(calls.length,before+1);assert.equal(calls.at(-1).params.q,"fan");
 assert(builderMarkup().includes("Find tags…"));assert(guideMarkup().includes("Customize search"));S.tagGuide="block";assert(guideMarkup().includes("until you unblock it"));
 S.favoriteTags={1:{id:1,name:"fantasy"}};S.favoriteExpanded.Tags=true;assert(quickGroups().includes('aria-expanded="true"'));assert(!quickGroups().includes('class="favorite-list" hidden'));
 S.tab="Search";render();assert($("#app").innerHTML.includes("Search titles or tags…"));
 S.mode="artist";S.query="A. Mori";assert(effectiveQuery().startsWith('artist:"A. Mori"'));
 S.mode="group";S.query="Studio";assert(effectiveQuery().startsWith('group:"Studio"'));
 S.mode="tags";S.query="full color";assert(effectiveQuery().startsWith('tag:"full color"'));
 S.mode="title";S.query="fantasy";S.searchReturn="Home";S.searchSnapshot={tab:"Home",y:330,items:[],pages:1,page:1,tagResults:[],error:"",loading:false,blocked:JSON.stringify(S.blockedTags)};
 S.include=[{id:1,name:"fantasy",type:"tag"}];S.exclude=[];openBuilder();assert.equal(S.tab,"Tags");assert(!S.browseAll);assert(!tagBrowserMarkup().includes('class="tagrow"'));
 const countBefore=calls.length;await tags();assert.equal(calls.length,countBefore);
 S.tagQuery="fan";await tags();assert.equal(calls.at(-1).params.q,"fan");
 toggleQuick({id:2,name:"adventure",type:"tag"});assert.equal(S.tab,"Tags");assert.equal(S.include.length,2);assert(builderActionsMarkup().includes("Show results (2 tags)"));
 cancelBuilder();assert.equal(S.tab,"Search");assert.equal(S.include.length,1);assert.equal(S.query,"fantasy");assert.equal(S.searchReturn,"Home");
 S.hideCompleted=false;assert(cover({id:1,english_title:"Long title",num_pages:40}).includes('class="cover-pages"'));assert(grid([{id:1,english_title:"Long title",num_pages:40}]).includes('class="cover-title"'));assert(!grid([{id:1,num_pages:40}]).includes('class="caption"'));
 // v0.11 reject unsafe media paths and hosts (fictional data only).
 S.cdn={image_servers:["https://images.example.invalid"],thumb_servers:["https://thumbs.example.invalid"]};
 assert.equal(imgUrl("/media/exact.webp","thumb"),"https://thumbs.example.invalid/media/exact.webp");
 for(const p of ["//evil.example/a","%2e%2e/a","a/%252e%252e/b","a%2fb","a%5cb","a?token=x","a#x","a/./b"])assert.equal(imgUrl(p,"image"),"");
 for(const h of ["http://images.example.invalid","https://user@images.example.invalid","https://127.0.0.1","https://localhost","https://test.local","https://images.example.invalid:444"]){S.cdn.image_servers=[h];assert.equal(imgUrl("/media/exact.webp","image"),"")}
 assert(settingsMarkup().includes("GitHub update checker is part of the Android app"));
 // v0.10 mock the ranked search, clear controls, and random selection.
 S.tab="Search";S.query="fantasy";S.mode="title";S.language="english";S.min=10;S.max=50;S.hideCompleted=true;
 S.include=[{id:8,name:"fantasy",type:"tag"}];S.exclude=[{id:9,name:"drama",type:"tag"}];S.tagsExpanded=false;render();
 assert.equal(filterCount(),3);assert(!$("#app").innerHTML.includes("Favorite tags"));assert(!$("#app").innerHTML.includes("Recently used"));assert(!selectedTags().includes("data-remove="));
 S.tagsExpanded=true;assert(selectedTags().includes("tag-positive"));assert(selectedTags().includes("tag-negative"));
 assert(searchRankings().includes('data-search-rank="monthly"'));assert(uiIcon("dice").includes("<rect"));
 S.favorites={"21":{id:21,english_title:"Beta",num_pages:40},"9":{id:9,english_title:"Alpha",num_pages:10}};S.favoriteOrder=["21","9"];S.favoriteSort="recent";assert.equal(sortedFavorites().map(x=>x.id).join(","),"9,21");S.favoriteSort="alpha";assert.equal(sortedFavorites().map(x=>x.id).join(","),"9,21");S.history=[{id:21}];S.favoriteSort="read";assert.equal(sortedFavorites().map(x=>x.id).join(","),"21,9");
 S.positions={"88":19};S.sort="weekly";S.loading=false;S.error="";S.cdn={image_servers:[],thumb_servers:[]};const randomCalls=[];
 api=async(path,params)=>{randomCalls.push({path,params});if(path.startsWith("gallery/"))return {id:77,title:{english:"Match"},pages:[],num_pages:25,tags:[]};return {result:[{id:77,english_title:"Match",num_pages:25,tag_ids:[8]},{id:88,english_title:"Completed",num_pages:20,tag_ids:[8]},{id:89,english_title:"Too long",num_pages:100,tag_ids:[8]}],num_pages:1}};
 await randomManga();assert.equal(S.detail.id,77);assert(randomCalls[0].params.query.includes('language:english'));assert(randomCalls[0].params.query.includes('tag:"fantasy"'));assert(randomCalls[0].params.query.includes('-tag:"drama"'));assert.equal(randomCalls[0].params.feed,"weekly");assert.equal(randomCalls.at(-1).path,"gallery/77");
 console.log("PASS: live PC query, layout, completion, scroll, tag paging, debounce, favorites and v0.10 filtered random, sorting and compact search assertions (mocked, no network)");
})()
`,ctx);

result.catch(err=>{console.error(err);process.exitCode=1});
