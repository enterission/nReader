const fs=require('fs'),vm=require('vm'),assert=require('assert');
const html=fs.readFileSync(require('path').join(__dirname,'../docs/preview/preview.html'),'utf8');

// v0.40: scoped catalogue search treatment; refresh retains Soft Rose.
assert(html.includes(".search-top .searchbox,.search-top .filter-trigger{background:#211a26;border:1px solid #382e41;border-radius:8px}"));
assert(html.includes(".search-top .searchbox .ui-icon,.search-top .filter-trigger{color:#baaabe}"));
assert(html.includes(".search-top .filter-trigger.on{color:var(--accent)}"));
assert(html.includes(".search-top .searchbox:focus-within,.search-top .filter-trigger.on{border-color:var(--accent)}"));
assert(html.includes("border-radius:24px;background:#35222f;color:#e39abb;font-size:13px"));
assert(!html.includes(".search-top .searchbox,.search-top .filter-trigger{background:#35222f"));
console.log("PASS: v0.40 catalogue search styling and preserved active filter/refresh accents");

// Cover metadata is part of a fixed, clipped media frame — never a caption row.
assert(html.includes('.grid .card{position:relative;width:100%;align-self:start;aspect-ratio:7/10;overflow:hidden'));
assert(html.includes('.grid .card>.cover{position:absolute;inset:0;width:100%;height:100%'));
assert(html.includes('.grid .card>.cover>.cover-title{position:absolute;inset:auto 0 0 0;'));
assert(html.includes('background:rgba(0,0,0,.66)'));
assert(html.includes('.grid .card>.cover.title-visible>.read-overlay{bottom:20px}'));
assert(html.includes('.grid.compact .card>.cover.title-visible>.read-overlay{bottom:16px}'));
assert(html.includes("min-height:44px")&&html.includes(".for-you-chip{display:flex;align-items:center;min-height:24px"));
let script=html.split('<script>')[1].split('</script>')[0].replace(/render\(\);\s*$/,'');
const elements=new Map();
const storage=new Map();
const handlers={};const viewport={scrollY:0,scrollTo(x,y){this.scrollY=y}};
const doc={querySelectorAll(){return []},querySelector(sel){if(!elements.has(sel))elements.set(sel,{innerHTML:'',className:'',textContent:'',classList:{toggle(){}},addEventListener(){},focus(){},appendChild(){}});return elements.get(sel)},addEventListener(type,fn){(handlers[type]??=[]).push(fn)},visibilityState:'visible'};
const ctx={document:doc,localStorage:{getItem:k=>storage.get(k)||null,setItem:(k,v)=>storage.set(k,v)},window:viewport,handlers,navigator:{},setTimeout,clearTimeout,console,assert,requestAnimationFrame:fn=>fn(),confirm:()=>true};
assert(html.includes("max-width:390px"));
assert(html.includes(".collection-item.new-collection{justify-content:center;min-height:44px"));assert(!html.includes("max-width:520px"));
assert(html.includes("overflow-x:auto;overflow-y:hidden"));
vm.createContext(ctx);
vm.runInContext(script+String.raw`
const ids=xs=>xs.map(x=>x.id).join(",");
assert.equal(ids(filter(data,"mountains beyond",[],[],true)),"03");
assert.equal(ids(filter(data,"beyond mountains",[],[],true)),"03");
assert.equal(ids(filter(data,"mountain beyond",[],[],true)),"");
assert.equal(ids(filter(data,'"the mountains"',[],[],true)),"03");
assert.equal(ids(filter(data,"quiet stars",[],[],true)),"01,05,09");
state.mode="tags";assert.equal(ids(filter(data,"mystery",[],[],true)),"02,07,08");
assert.equal(ids(filter(data,"color adventure",[],[],true)),"01,05,10");
state.mode="title";
state.languages=["chinese"];assert.equal(ids(filter(data,"",[],[],true)),"04,08,12");
state.languages=[];assert.equal(applyRange(101,1000),true);
assert.equal(ids(filter(data,"",[],[],true)),"11,12");
assert.equal(applyRange(1001,1000),false);assert.equal(state.min,101);
assert.equal(applyRange(50,20),false);assert.equal(applyRange(-1,20),false);assert.equal(applyRange(0,1000),true);
assert.equal(startPage(data[0]),0);state.positions["01"]=8;assert.equal(startPage(data[0]),8);
assert.equal(completed(data[0]),false);
assert(cover(data[0]).includes("9 / 28"));
markProgress(data[0],true);assert.equal(completed(data[0]),true);assert.equal(startPage(data[0]),0);
assert(cover(data[0]).includes("Completed"));assert(state.history.includes("01"));
state.hideCompleted=true;assert.equal(filter(data,"",[],[],true).length,11);
markProgress(data[0],false);assert.equal(completed(data[0]),false);assert.equal(state.positions["01"],undefined);
assert.equal(filter(data,"",[],[],true).length,12);
assert(grid(data).includes("data-more"));
state.limit=12;assert(!grid(data).includes("data-more"));
state.tab="Search";state.filtersOpen=true;render();assert(document.querySelector("#app").innerHTML.includes("min-pages"));
state.tab="Home";state.filtersOpen=false;render();assert(document.querySelector("#app").innerHTML.includes("data-feed"));
// v0.7: OR selection, concise presets and navigation/scroll restoration.
assert.equal(ids(filter(data,"",[],[],true)),"01,02,03,04,05,06,07,08,09,10,11,12");
state.languages=toggleLanguage(toggleLanguage([],"english"),"japanese");
assert.equal(ids(filter(data,"",[],[],true)),"01,02,03,05,06,07,09,10,11");
assert.equal(filterCount(),2); // languages and Hide completed
assert.equal(toggleLanguage(state.languages,"all").length,0);
assert.equal(toggleLanguage(state.languages,"chinese").length,0);
state.languages=[];state.hideCompleted=false;
assert.equal(pagePresets.map(p=>p[2]).join("|"),"Any|0–50|0–100|100+");
applyRange(0,50);assert.equal(ids(filter(data,"",[],[],true)),"01,02,04,05,06,07,08,09");
applyRange(0,100);assert.equal(filter(data,"",[],[],true).length,10);
applyRange(0,1000);
assert.equal(Object.values(feedTabs).join("|"),"Latest|Today|Weekly|Monthly|All time");
assert.equal(feeds.weekly,"Weekly");assert.equal(feeds.monthly,"Monthly");
assert.equal(Object.keys(navIcons).join(","),"Home,Tags,Favorites,History");
assert(!nav().includes('data-tab="Search"'));
assert(nav().includes('data-tab="History"'));
state.tab="Home";state.limit=12;window.scrollY=410;enterSearch();
assert.equal(state.tab,"Search");assert.equal(state.searchReturnY,410);assert.equal(state.searchReturnLimit,12);assert.equal(state.limit,6);
closeSearch();assert.equal(state.tab,"Home");assert.equal(state.limit,12);assert.equal(window.scrollY,410);
state.tab="Tags";state.limit=8;window.scrollY=125;enterSearch();closeSearch();assert.equal(state.tab,"Tags");assert.equal(window.scrollY,125);
state.tab="Favorites";state.limit=12;enterSearch();closeSearch();assert.equal(state.tab,"Favorites");assert.equal(state.limit,12);
state.tab="History";state.limit=6;enterSearch();closeSearch();assert.equal(state.tab,"History");
const click=d=>{const b={dataset:d,closest(){return b}};handlers.click.forEach(fn=>fn({target:{matches(){return false},closest(){return b}}}))};
state.tab="Search";state.filtersOpen=true;draftLanguages=[];
const markup=filterMarkup();assert(markup.indexOf("range-presets")<markup.indexOf("range-row"));assert(!markup.includes('id="language"'));assert(markup.includes('data-language="japanese"'));
$("#min-pages").value="0";$("#max-pages").value="1000";$("#hide-completed").checked=false;
click({language:"english"});click({language:"japanese"});click({range:"0,50"});assert.equal(draftLanguages.join(","),"english,japanese");assert.equal($("#max-pages").value,"50");
click({applyFilters:""});assert.equal(state.languages.join(","),"english,japanese");assert.equal(state.max,50);assert(!state.filtersOpen);
click({filters:""});click({resetFilters:""});assert.equal(draftLanguages.length,0);assert.equal(state.max,50);click({applyFilters:""});assert.equal(state.max,1000);assert.equal(state.languages.length,0);
click({filters:""});$("#min-pages").value="80";$("#max-pages").value="20";click({applyFilters:""});assert(state.filtersOpen);assert($("#filter-error").textContent.includes("valid range"));
// v0.8: large tag index, clickable guide, wrapping favorites and shared search label.
state.tab="Tags";state.browseAll=true;state.tagQuery="";state.tagLetter="All";state.tagSort="popular";state.tagLimit=8;
const popular=matchingTags();assert(popular.every((t,i)=>i===0||tagCounts[popular[i-1]]>=tagCounts[t]));
state.tagSort="name";assert.equal(matchingTags().join("|"),allTags.slice().sort((a,b)=>a.localeCompare(b)).join("|"));
state.tagLetter="A";assert(matchingTags().every(t=>t.toLowerCase().startsWith("a")));
state.tagLetter="All";state.tagQuery="fan";assert.equal(matchingTags().join(","),"fantasy");
state.tagQuery="not-found";assert(tagRowsMarkup().includes("No matching tags"));
state.tagQuery="";assert(tagRowsMarkup().includes("data-tag-more"));
loadMoreTags();assert(!tagRowsMarkup().includes("data-tag-more"));
render();assert(!state.builderReturn&&$("#app").innerHTML.includes("data-tags-advanced"));assert($("#app").innerHTML.includes("Find tags…"));assert(!tagRowMarkup("fantasy").includes("data-include"));
assert(guideMarkup().includes("Tap a tag to include it"));assert(!guideMarkup().includes("data-tag-guide"));
click({tagAlphabet:""});assert(state.tagAlphabetOpen);click({tagLetter:"M"});assert.equal(state.tagLetter,"M");assert(!state.tagAlphabetOpen);
state.favoriteTags=allTags.slice();state.favoriteExpanded.Tags=false;assert(quickGroups().includes("favorite-list"));assert(quickGroups().includes('aria-expanded="false"'));assert(quickGroups().includes('class="favorite-list" hidden'));
click({favoriteExpand:""});assert(state.favoriteExpanded.Tags);assert(quickGroups().includes('aria-expanded="true"'));assert(!quickGroups().includes('class="favorite-list" hidden'));
state.tab="Search";state.mode="title";assert(!state.favoriteExpanded.Search);assert(searchTop().includes("Search titles, tags, artists or groups"));assert(!searchTop().includes("search-modes"));
state.mode="all";assert.equal(ids(filter(data,"Mori",[],[],true)),"01,07");assert.equal(ids(filter(data,"Lantern Studio",[],[],true)),"01,04,07,10");
// v0.9: hidden index, editable search builder, search modes, compact covers.
state.tab="Home";state.browseAll=false;state.tagQuery="";state.tagLetter="All";state.query="Mori";state.mode="artist";state.include=[];state.exclude=[];state.filtersOpen=false;
assert.equal(ids(filter(data,"Mori",[],[],true)),"01,07");
assert.equal(ids(filter(data,"Mori",["adventure"],[],true)),"01,07");
state.mode="group";assert.equal(ids(filter(data,"Lantern Studio",[],[],true)),"01,04,07,10");
state.mode="artist";window.scrollY=330;enterSearch();state.include=["fantasy"];
assert(!activeTags().includes("+ Add tags"));assert(filterMarkup().includes("Advanced search"));click({addTags:""});assert.equal(state.tab,"Tags");
assert($("#app").innerHTML.includes("Advanced search"));assert(builderMarkup().includes("+ Include"));assert(builderMarkup().includes("Exclude"));
assert(!tagBrowserMarkup().includes('class="tagrow"'));assert(tagBrowserMarkup().includes('Browse all tags'));
state.tagQuery="fan";assert(tagBrowserMarkup().includes('data-include="fantasy"'));state.tagQuery="";
click({browseTags:""});assert(state.browseAll);assert(tagBrowserMarkup().includes('data-include='));
click({quick:"adventure"});assert.equal(state.tab,"Tags");assert(state.include.includes("adventure"));
click({exclude:"mystery"});assert(state.exclude.includes("mystery"));assert(builderActionsMarkup().includes("Show results (3 tags)"));
click({showResults:""});assert.equal(state.tab,"Search");assert.equal(state.query,"Mori");assert.equal(state.mode,"artist");assert.equal(state.searchReturn,"Home");
assert.equal(ids(filter(data,state.query,state.include,state.exclude,true)),"01");
click({addTags:""});click({clear:""});click({builderBack:""});assert(state.include.includes("fantasy"));assert(state.exclude.includes("mystery"));closeSearch();assert.equal(window.scrollY,330);
assert(grid(data).includes('class="cover-pages"'));assert(grid(data).includes('class="cover-title"'));assert(!grid(data).includes('class="caption"'));assert(!grid(data).includes('class="info"'));
settings.titles=false;settings.pageCount=false;assert(!grid(data).includes('class="cover-title"'));assert(!grid(data).includes('class="cover-pages"'));settings.titles=true;settings.pageCount=true;
// v0.10: actual sorting, minimized selection, title alignment and random query.
state.tab="Search";state.mode="title";state.query="rain";state.include=["fantasy"];state.exclude=["mystery"];state.tagsExpanded=false;state.languages=["english"];state.min=20;state.max=60;render();
assert($("#app").innerHTML.includes("data-search-rank"));
assert(!$("#app").innerHTML.includes("Favorite tags"));assert(!$("#app").innerHTML.includes("Frequently used"));assert(!$("#app").innerHTML.includes("Recently used"));
assert(activeTags().includes('class="tag-count">2'));assert(!activeTags().includes("−1"));assert(!activeTags().includes('data-remove='));
click({toggleTags:""});assert(activeTags().includes('tag-positive'));assert(activeTags().includes('tag-negative'));assert(activeTags().includes('data-remove='));
click({queryClear:""});assert.equal(state.query,"");assert.equal(state.include.join(","),"fantasy");assert.equal(state.exclude.join(","),"mystery");assert.equal(state.languages.join(","),"english");assert.equal(state.max,60);
click({searchRank:"weekly"});assert.equal(state.sort,"weekly");
const matching=filter(data,"",state.include,state.exclude,true);assert(matching.length>0);randomManga();assert(matching.some(g=>g.id===state.detail));state.detail=null;
state.favorites=["01","07","02"];state.favoriteSort="recent";assert.equal(ids(sortedFavorites()),"02,07,01");
state.favoriteSort="alpha";assert(sortedFavorites().every((g,i,a)=>!i||a[i-1].title.localeCompare(g.title)<=0));
state.favoriteSort="pages";assert(sortedFavorites().every((g,i,a)=>!i||a[i-1].pages<=g.pages));
state.history=["07","01"];state.favoriteSort="read";assert.equal(ids(sortedFavorites()),"07,01,02");
assert(cover(data[0]).includes('class="title-text"'));
state.detail=null;state.settingsOpen=false;state.tab="Home";state.apiHelp=false;render();
assert(!$("#app").innerHTML.includes("API key required"));
state.settingsOpen=true;state.settingsSection="Connection & sync";render();assert($("#app").innerHTML.includes("API not connected"));
click({apiHelp:""});assert(state.apiHelp);assert($("#app").innerHTML.includes("How to connect"));assert($("#app").innerHTML.includes("does not accept real keys"));assert($("#app").innerHTML.includes("reconnects automatically"));assert($("#app").innerHTML.includes("stored") || $("#app").innerHTML.includes("stores your key encrypted"));assert(!$("#app").innerHTML.includes('type="password"'));
click({apiClose:""});assert(!state.apiHelp);
console.log("PASS: guest-mode preview startup and safe optional API setup");
state.detail=null;state.settingsOpen=true;state.updateAvailable=false;state.updateDialog=false;state.settingsSection="Updates";render();
assert($("#app").innerHTML.includes("Installed version · v0.46"));
assert($("#app").innerHTML.includes("Check for updates"));
click({updateCheck:""});assert(state.updateDialog);assert($("#app").innerHTML.includes("Update available"));assert($("#app").innerHTML.includes("Example release only"));
click({updateDownload:""});assert($("#app").innerHTML.includes("no APK was downloaded"));
click({updateLater:""});assert(!state.updateDialog);assert(state.updateAvailable);assert($("#app").innerHTML.includes("What’s new"));
click({updateNotes:""});assert(state.updateDialog);
click({updateLater:""});assert(!state.updateDialog);
console.log("PASS: v0.12 simulated update check, changelog, download and later");
click({settingsSection:"Display & reader"});assert(settingsMarkup().includes("Gallery layout"));
assert(!settingsMarkup().includes("Comfortable"));
click({choice:"columns",value:"3"});assert.equal(settings.columns,3);assert(grid(data).includes("grid three"));
settings.lock=true;click({settingsSection:"Privacy"});assert(settingsMarkup().includes("Auto-lock delay"));
click({choice:"lockDelay",value:"30"});assert.equal(settings.lockDelay,30);
assert(settingsMarkup().includes("Hide app previews"));
assert(settingsMarkup().includes("Immediately"));
click({choice:"lockDelay",value:"0"});assert.equal(settings.lockDelay,0);
click({settingsSection:"Data & storage"});assert(settingsMarkup().includes("Export"));
assert(cover(data[0]).includes("cover-language"));
state.settingsOpen=false;state.tab="Search";state.mode="all";state.query="1";state.include=[];state.exclude=[];state.languages=[];state.min=0;state.max=1000;assert.equal(ids(filter(data,"1",[],[],true)),"01");
state.query="Mori adventure";assert.equal(ids(filter(data,state.query,[],[],true)),"01,07");
state.detail="01";state.reading=true;state.vertical=false;state.chrome=true;render();
assert($("#app").innerHTML.includes("compact-reader"));
assert(!$("#app").innerHTML.includes("data-full"));assert(!$("#app").innerHTML.includes("data-hide"));
assert(!$("#app").innerHTML.includes("data-zoom"));assert($("#app").innerHTML.includes("data-mode=\"swipe\""));assert($("#app").innerHTML.includes("data-direction"));
state.reading=false;state.detail=null;
console.log("PASS: v0.12 unified search, distinct tag overview, compact reader, language markers, 3 columns and auto-lock setting");
// v0.13 cover-first detail links, typed filtering, return scroll, sync simulation.
state.mode="all";state.tab="Home";state.detail="01";state.query="";state.include=[];state.exclude=[];render();
const hero=$("#app").innerHTML;
assert(hero.indexOf("detail-hero")<hero.indexOf("data-read"));assert(hero.indexOf("data-read")<hero.indexOf("detail-meta"));
assert(hero.includes('class="creator-card"'));assert(hero.includes('data-copy-id="01"'));assert(hero.includes('data-detail-kind="artist"'));assert(hero.includes('data-detail-kind="group"'));
assert(hero.includes('data-detail-kind="language"'));assert(hero.includes('data-detail-kind="tag"'));
window.scrollY=370;click({detailKind:"artist",detailValue:"A. Mori"});assert.equal(state.tab,"Search");assert.equal(state.detail,null);
assert.equal(ids(filter(data,state.query,state.include,state.exclude,true)),"01,07");
closeSearch();assert.equal(state.detail,"01");assert.equal(state.tab,"Home");assert.equal(window.scrollY,370);
click({detailKind:"group",detailValue:"Lantern Studio"});assert.equal(ids(filter(data,state.query,state.include,state.exclude,true)),"01,04,07,10");closeSearch();
state.settingsOpen=true;state.settingsSection="Connection & sync";render();assert(!syncSettingsMarkup().includes("Sync now"));click({previewAccount:""});settings.syncPreview=true;render();assert($("#app").innerHTML.includes("Connection &amp; sync")||$("#app").innerHTML.includes("Connection & sync"));click({syncPreview:""});assert($("#app").innerHTML.includes("No account data was accessed"));
console.log("PASS: cover-first details, typed navigation, scroll restoration and offline sync preview");

state.settingsOpen=false;state.detail=null;state.tab="Favorites";render();
click({sortToggle:"favorite"});assert(favoriteSortMarkup().includes("data-sort-value"));click({sortKind:"favorite",sortValue:"pages"});assert.equal(state.favoriteSort,"pages");assert(!state.favoriteSortOpen);
state.tab="Tags";state.browseAll=true;render();click({tagSort:"popular"});assert(tagBrowserMarkup().includes('data-tag-sort="popular"'));click({tagSort:"name"});assert.equal(state.tagSort,"name");assert(tagIndexMarkup().includes("Jump to letter"));assert(tagRowsMarkup().includes("tag-letter-section"));
state.settingsOpen=true;state.settingsSection="Display & reader";state.updateAvailable=false;render();assert(settingsMarkup().includes("mini-grid"));assert(!settingsMarkup().includes("green-dot"));assert(!settingsMarkup().includes("Auto-lock delay"));
state.updateAvailable=true;state.settingsSection="";assert(settingsMarkup().includes("green-dot"));click({settingsSection:"Connection & sync"});click({apiHelp:""});assert($("#app").innerHTML.includes("www.nhentai.net"));assert($("#app").innerHTML.includes("Create API Key"));assert($("#app").innerHTML.includes("<strong>Settings</strong> > <strong>Connection &amp; sync</strong> > <strong>Connect API key</strong>"));assert(!$("#app").innerHTML.includes('type="password"'));click({apiClose:""});
assert(!settingsMarkup().includes("setup instructions included"));
state.settingsOpen=false;state.tab="Tags";state.builderReturn=null;state.tagQuery="";state.browseAll=false;render();
const overview=tagBrowserMarkup();assert(overview.indexOf("data-browse-tags")<overview.indexOf('data-saved-tag-menu="favorites"')&&overview.indexOf('data-saved-tag-menu="favorites"')<overview.indexOf('data-saved-tag-menu="blocked"'));assert(!overview.includes("menu-count"));
state.tagQuery="fa";updateTagRows();assert($("#tag-default").hidden);state.tagQuery="";updateTagRows();assert(!$("#tag-default").hidden);
// v0.15 header, pinned tag search, and compact register.
state.tab="Home";state.settingsOpen=false;render();
assert($("#app").innerHTML.includes('<span class="brand-accent">n</span>Reader'));assert($("#app").innerHTML.includes('brand-logo'));assert(!$("#app").innerHTML.includes('<small>Popular</small>'));
state.tab="Tags";state.browseAll=false;state.tagQuery="";render();
assert($("#app").innerHTML.indexOf('id="tag-query"')<$("#app").innerHTML.indexOf('</header>'));assert.equal(($("#app").innerHTML.match(/id="tag-query"/g)||[]).length,1);
click({browseTags:""});assert(state.browseAll);assert($("#app").innerHTML.includes("Browse tags"));assert(tagRowsMarkup().includes('tag-title-count'));assert(!tagRowsMarkup().includes('tag-register-labels'));assert(!tagRowMarkup("fantasy").includes('class="muted"'));
click({tagSort:"name"});assert(tagRowsMarkup().includes('tag-letter-section'));click({tagAlphabet:""});assert(tagIndexMarkup().indexOf('data-tag-letter="A"')<tagIndexMarkup().indexOf('data-tag-letter="All"'));click({tagLetter:"F"});assert.equal(state.tagLetter,"F");
click({tagSort:"popular"});assert.equal(state.tagLetter,"All");assert(!tagIndexMarkup().includes("Jump to letter"));
click({browseBack:""});assert(!state.browseAll);assert.equal(state.tagQuery,"");
console.log("PASS: nReader branding, Latest tab order, clean Home header, fixed tag-search header and sectioned register");
console.log("PASS: Tags overview accordion order, count labels and dynamic search visibility");
console.log("PASS: v0.14 custom sort menus, settings accordion, simulated green update marker, API setup and compact detail UI");
console.log("PASS: preview search, filters, progress, paging, navigation and v0.10 compact search, favorites sorting, filtered random, cover and tag builder assertions");

// v0.17 direct language selection keeps the current search and ranking.
state.settingsOpen=false;state.detail=null;state.tab="Search";state.mode="all";state.query="";state.include=["fantasy"];state.exclude=[];state.languages=[];state.min=0;state.max=1000;state.hideCompleted=false;state.sort="monthly";render();
const originalQuery=state.query,originalSort=state.sort,originalTags=state.include.join(",");
assert(searchLanguages().includes('aria-label="Filter results by language"'));
for(const lang of ["english","japanese","chinese"]){
 click({searchLanguage:lang});assert.equal(state.languages.join(","),lang);
 assert.equal(state.query,originalQuery);assert.equal(state.sort,originalSort);assert.equal(state.include.join(","),originalTags);
 assert(filter(data,state.query,state.include,state.exclude,true).every(g=>g.language===lang));
 assert(searchLanguages().includes('data-search-language="'+lang+'"'));
}
click({searchLanguage:"all"});assert.equal(state.languages.length,0);assert.equal(state.include.join(","),originalTags);
// v0.18: custom fields are collapsed, explicit draft range is applied to Random only.
state.tab="Search";state.detail=null;state.filtersOpen=true;state.query="";state.include=[];state.exclude=[];state.blockedTags=[];state.languages=[];state.min=0;state.max=1000;state.hideCompleted=false;
assert(filterMarkup().includes('id="custom-range-fields" hidden'));
assert(searchTop().includes("data-search-close"));
$("#custom-range-fields").hidden=true;click({customRange:""});assert.equal($("#custom-range-fields").hidden,false);
click({range:"0,50"});assert.equal($("#custom-range-fields").hidden,true);
draftLanguages=["chinese"];$("#min-pages").value="0";$("#max-pages").value="25";$("#hide-completed").checked=false;
click({random:""});assert.equal(state.detail,"04");assert.equal(state.max,1000);assert.equal(state.languages.length,0);
state.detail=null;
console.log("PASS: v0.18 custom range disclosure and draft-filtered Random");
console.log("PASS: v0.17 quick language filters preserve search tags and ranking");

// v0.19: grid taps must lead to Details even when history already contains page 1.
state.settingsOpen=false;state.reading=false;state.detail=null;state.tab="Favorites";settings.history=true;state.positions["01"]=0;
render();click({open:"01"});assert.equal(state.detail,"01");assert.equal(state.reading,false);
assert($("#app").innerHTML.includes("Continue · page 1"));
state.positions["01"]=8;render();assert($("#app").innerHTML.includes("Continue · page 9"));
settings.vertical=false;settings.immersive=false;settings.autoHide=false;click({read:""});assert(state.reading);assert.equal(state.page,8);
assert($("#app").innerHTML.includes('class="reader-float back"'));assert(!$("#app").innerHTML.includes('class="reader-float count"'));assert($("#app").innerHTML.includes("reader-arrows"));
assert(!$("#app").innerHTML.includes("<header>"));
click({back:""});assert(!state.reading);assert.equal(state.detail,"01");
state.detail=null;state.tab="Tags";state.include=["fantasy"];state.exclude=[];state.languages=[];enterSearch();render();
const resultMarkup=$("#app").innerHTML;
assert(resultMarkup.indexOf("search-rankings")<resultMarkup.indexOf("search-language-bar"));
assert(resultMarkup.indexOf("search-language-bar")<resultMarkup.indexOf("active-search-tags"));
click({searchLanguage:"japanese"});click({searchRank:"weekly"});assert.equal(state.languages.join(","),"japanese");assert.equal(state.include.join(","),"fantasy");
state.settingsOpen=true;state.settingsSection="Connection & sync";state.previewAccount=false;render();
assert(!settingsMarkup().includes("Account sync"));assert(!settingsMarkup().includes('data-settings-section="API connection"'));
assert.equal((settingsMarkup().match(/data-api-help/g)||[]).length,1);assert(!settingsMarkup().includes("Sync now"));
click({previewAccount:""});assert(settingsMarkup().includes("Sync favorites"));assert(!settingsMarkup().includes("Connect API key"));
console.log("PASS: v0.19 Details before reading, floating reader controls, tag results language ranking, single connection menu");


// v0.20: no table columns; a single tag navigation action contains both the chevron and count.
state.settingsOpen=false;state.reading=false;state.detail=null;state.tab="Tags";state.builderReturn=null;state.browseAll=true;
state.tagQuery="";state.tagLetter="All";state.tagSort="popular";state.tagLimit=allTags.length;state.tagMenu=null;state.blockedTags=[];state.favoriteTags=["fantasy"];render();
const tagMarkup20=tagRowMarkup("fantasy");
assert(tagMarkup20.includes('class="tag-main tag-name-button"'));
assert(tagMarkup20.indexOf('tag-navigation-arrow')<tagMarkup20.indexOf('<strong>fantasy</strong>'));
assert(tagMarkup20.indexOf('tag-title-count')<tagMarkup20.indexOf('data-tag-star'));
assert(tagMarkup20.includes('stroke-width="2.3"'));
assert(tagMarkup20.includes('data-tag-options="fantasy"'));
assert(!tagMarkup20.includes('data-block=')&&!tagMarkup20.includes('data-tag-block-action'));
assert(!tagRowsMarkup().includes("tag-register-labels"));
click({tagOptions:"fantasy"});assert.equal(state.tagMenu,"fantasy");assert(tagRowMarkup("fantasy").includes('data-tag-block-action="fantasy"'));
click({tagBlockAction:"fantasy"});assert(state.blockedTags.includes("fantasy"));assert.equal(state.tagMenu,null);
assert(tagRowMarkup("fantasy").includes("Blocked"));assert(tagRowMarkup("fantasy").includes("disabled"));assert(!state.favoriteTags.includes("fantasy"));assert(tagRowMarkup("fantasy").match(/<button[^>]+data-tag-star="fantasy"[^>]+disabled/));click({tagStar:"fantasy"});assert(!state.favoriteTags.includes("fantasy"));
click({filter:"fantasy"});assert.equal(state.tab,"Tags"); // blocked cannot open
click({tagOptions:"fantasy"});assert(tagRowMarkup("fantasy").includes("Unblock tag"));click({tagBlockAction:"fantasy"});assert(!state.blockedTags.includes("fantasy"));assert(!state.favoriteTags.includes("fantasy"));
click({tagStar:"fantasy"});assert(state.favoriteTags.includes("fantasy"));click({tagStar:"fantasy"});assert(!state.favoriteTags.includes("fantasy"));click({tagStar:"fantasy"});assert(state.favoriteTags.includes("fantasy"));
click({tagSort:"name"});assert(tagRowsMarkup().includes("tag-letter-section"));assert(tagRowMarkup("fantasy").includes("tag-navigation-arrow"));
click({tagAlphabet:""});click({tagLetter:"F"});assert(matchingTags().every(t=>t[0].toUpperCase()==="F"));
window.scrollY=245;click({filter:"fantasy"});assert.equal(state.tab,"Search");assert.deepEqual(state.include,["fantasy"]);closeSearch();
assert.equal(state.tab,"Tags");assert.equal(state.tagLetter,"F");assert.equal(state.tagSort,"name");assert.equal(window.scrollY,245);
state.tab="Search";state.query="";state.include=[];state.exclude=[];state.blockedTags=[];openBuilder();state.browseAll=true;
const builderRow20=tagRowMarkup("fantasy");assert(builderRow20.includes('data-include="fantasy"'));assert(builderRow20.includes('data-exclude="fantasy"'));
assert(!builderRow20.includes("tag-navigation-arrow")&&!builderRow20.includes('data-filter="fantasy"'));
click({include:"fantasy"});assert(state.include.includes("fantasy"));click({exclude:"fantasy"});assert(!state.include.includes("fantasy"));assert(state.exclude.includes("fantasy"));
assert(!builderRow20.includes("data-tag-options"));assert(!builderRow20.includes("data-tag-block-action"));
assert(builderRow20.indexOf("data-exclude")<builderRow20.indexOf("data-tag-star"));
click({tagOptions:"fantasy"});click({tagBlockAction:"fantasy"});assert(state.exclude.includes("fantasy"));assert(!state.blockedTags.includes("fantasy"));
click({showResults:""});assert.equal(state.tab,"Search");
console.log("PASS: v0.20 tag navigation, two-line metadata, separate options, favorites, block/unblock, A–Z return position and builder controls");


// v0.21: related detail navigation, restart, reader controls and mock lock screen.
state.settingsOpen=false;state.lockPreview=false;state.reading=false;state.detail=null;state.blockedTags=[];relatedReturns.length=0;
state.positions["01"]=9;state.tab="Home";settings.history=true;settings.vertical=false;settings.immersive=false;
render();click({open:"01"});assert($("#app").innerHTML.includes("Recommended hentai"));
assert($("#app").innerHTML.includes('data-read aria-label="Read gallery"'));assert(!relatedMarkup(data[0]).includes('data-related="01"'));
const suggested=relatedMarkup(data[0]).match(/data-related="([^"]+)"/)[1];
window.scrollTo(0,240);click({related:suggested});assert.equal(state.detail,suggested);click({back:""});assert.equal(state.detail,"01");assert.equal(window.scrollY,240);
click({detailOptions:""});assert($("#app").innerHTML.includes("Start from first page"));click({restart:""});assert.equal(state.page,0);assert(state.reading);
assert(!$("#app").innerHTML.includes("Tap page to show controls"));assert(!$("#app").innerHTML.includes("data-zoom"));
assert($("#app").innerHTML.includes('aria-label="First page"'));assert($("#app").innerHTML.includes('aria-label="Last page"'));
click({jump:"6"});assert.equal(state.page,6);click({jump:"0"});assert.equal(state.page,0);
click({mode:"scroll"});assert(state.vertical);assert(!$("#app").innerHTML.includes("data-direction"));click({mode:"swipe"});assert(!state.vertical);
click({back:""});state.settingsOpen=true;state.settingsSection="Privacy";render();click({previewLock:""});assert($("#app").innerHTML.includes("App locked"));assert($("#app").innerHTML.includes("Visual preview only"));click({previewUnlock:""});assert(!state.lockPreview);
console.log("PASS: v0.21 recommendation back/scroll, cover links, restart, arrows, mode buttons and lock preview");

// v0.22: no new search bar, direct edit on existing row; filter draft commit and cancel.
state.tab="Search";state.detail=null;state.settingsOpen=false;state.filtersOpen=false;state.include=[];state.exclude=[];state.languages=[];state.min=0;state.max=1000;state.hideCompleted=false;state.blockedTags=[];render();
assert(!activeTags().includes("data-toggle-tags"));assert(searchTop().includes("data-gallery-cycle"));assert(!activeTags().includes("data-gallery-cycle"));assert(!$("#app").innerHTML.includes("Advanced search"));
click({filters:""});assert(filterMarkup().includes("Advanced search"));draftLanguages=["japanese"];$("#min-pages").value="5";$("#max-pages").value="50";$("#hide-completed").checked=true;
click({addTags:""});assert.equal(state.tab,"Tags");assert.equal(state.languages[0],"japanese");assert.equal(state.min,5);assert.equal(state.max,50);assert(state.hideCompleted);
assert(!header("Advanced search").includes("data-settings"));
click({include:"adventure"});assert(state.include.includes("adventure"));assert(tagRowMarkup("adventure").includes("included"));
click({include:"adventure"});assert(!state.include.includes("adventure"));
click({exclude:"adventure"});assert(state.exclude.includes("adventure"));click({include:"adventure"});assert(!state.exclude.includes("adventure"));assert(state.include.includes("adventure"));
state.blockedTags=["mystery"];assert(tagRowMarkup("mystery").includes("disabled"));click({exclude:"mystery"});assert(!state.exclude.includes("mystery"));
click({showResults:""});assert.equal(state.tab,"Search");assert.equal(state.max,50);assert(state.hideCompleted);assert(activeTags().includes("data-edit-tags"));
click({editTags:""});assert.equal(state.tab,"Tags");click({clear:""});click({builderBack:""});assert(state.include.includes("adventure"));assert.equal(state.max,50);
click({filters:""});draftLanguages=["english"];$("#min-pages").value="0";$("#max-pages").value="100";$("#hide-completed").checked=false;click({addTags:""});assert.equal(state.max,100);click({builderBack:""});assert.equal(state.max,50);assert.equal(state.languages[0],"japanese");assert(state.hideCompleted);
assert.equal(relatedLayout(5,2).count,4);assert.equal(relatedLayout(6,2).count,6);assert.equal(relatedLayout(5,3).columns,3);assert.equal(relatedLayout(6,4).count,6);
state.settingsOpen=false;state.detail=null;state.tab="Home";state.feed="today";state.blockedTags=[];state.limit=6;render();assert(grid(data).includes("data-more"));loadMore();assert(state.limit>6);
settings.vertical=true;state.settingsSection="Display & reader";assert(!settingsMarkup().includes("Reading direction"));settings.vertical=false;assert(settingsMarkup().includes("Reading direction"));
console.log("PASS: v0.22 compact Advanced search, row toggles, filter transaction, related layouts, Today preview and Swipe-only direction");

// v0.23: paired filter actions, lower unlock, and nonzero page handoff.
state.tab="Search";state.detail=null;state.reading=false;state.filtersOpen=true;state.settingsOpen=false;
render();const sheet=filterMarkup();const pair=sheet.match(/<div class="filter-side-actions">([\s\S]*?)<\/div>/)[1];
assert(pair.includes("data-custom-range"));assert(pair.includes("data-random"));
assert.equal((sheet.match(/data-random/g)||[]).length,1);assert(sheet.includes('id="custom-range-fields" hidden'));
$("#min-pages").value="8";$("#max-pages").value="30";$("#custom-range-fields").hidden=true;syncFilterButtons();setCustomOpen(true);
assert.equal($("#custom-label").textContent,"Custom range");setCustomOpen(false);assert.equal($("#custom-label").textContent,"8–30 pages");
state.filtersOpen=false;state.tab="Home";state.detail="01";state.positions["01"]=8;settings.vertical=false;settings.history=true;beginReading();
assert.equal(state.page,8);click({mode:"scroll"});assert(state.vertical);assert.equal(state.page,8);assert($( "#app").innerHTML.includes('id="slider-count">9 /'));
click({jump:"13"});assert.equal(state.page,13);click({mode:"swipe"});assert(!state.vertical);assert.equal(state.page,13);assert.equal(state.positions["01"],13);
click({mode:"scroll"});click({mode:"swipe"});assert.equal(state.page,13);
click({back:""});state.settingsOpen=true;state.settingsSection="Privacy";render();click({previewLock:""});
assert(lockMarkup().includes('class="lock-brand"'));assert(lockMarkup().includes('class="lock-actions"'));assert(!lockMarkup().includes("For you"));
console.log("PASS: v0.23 paired filter actions, lower unlock and nonzero reader mode handoff (preview state)");
state.lockPreview=false;state.settingsOpen=false;state.detail=null;state.reading=false;state.tab="Tags";state.browseAll=false;state.savedTagView=null;state.tagQuery="";state.favoriteTags=["fantasy","drama"];state.blockedTags=["drama"];render();
click({savedTagMenu:"favorites"});assert.equal(matchingTags().join(","),"fantasy");assert($("#app").innerHTML.includes("Favorite tags"));assert(!tagRowsMarkup().includes("drama"));click({browseBack:""});assert.equal(state.savedTagView,null);
click({savedTagMenu:"blocked"});assert.equal(matchingTags().join(","),"drama");assert(tagRowsMarkup().includes("Blocked"));click({browseBack:""});
state.tab="Home";state.favoriteTags=["fantasy"];state.blockedTags=["drama"];state.favorites=["01"];state.history=[];state.positions={"03":53};state.languages=["english"];settings.history=true;render();click({personal:""});
assert(state.personal);assert(state.personalIds.length>0);assert(!state.personalIds.includes("01"));assert(!state.personalIds.includes("03"));assert(!state.personalIds.includes("04"));assert(state.personalIds.every(id=>!data.find(g=>g.id===id).tags.includes("drama")));assert($("#app").innerHTML.includes("Refresh"));click({feed:"today"});assert(!state.personal);
console.log("PASS: v0.24 independent saved tag registers, local personal feed, blocks and completed exclusions");
assert(lockMarkup().indexOf("App lock can be disabled in Settings.")>lockMarkup().indexOf("App locked"));
assert(lockMarkup().indexOf("App lock can be disabled in Settings.")<lockMarkup().indexOf("data-preview-unlock"));
assert($("#app").innerHTML.includes("for-you-tab"));
assert($("#app").innerHTML.includes(headerMark));
console.log("PASS: v0.25 lock hint, compact branding and touch target");

state.tab="Favorites";state.detail=null;state.reading=false;state.blockedTags=[];state.downloads=[];state.downloadsOpen=false;render();
click({libraryView:"downloads"});assert(state.downloadsOpen);assert($("#app").innerHTML.includes("0 downloaded"));
state.detail="01";render();const details26=$("#app").innerHTML;assert(details26.indexOf("data-read")<details26.indexOf('data-download="01"'));assert(details26.indexOf('data-download="01"')<details26.indexOf('data-fav="01"'));
click({download:"01"});assert(pendingConfirmation);assert(!state.downloadProgress);click({confirmAccept:""});assert(state.downloadProgress);assert.equal(state.downloads.length,0);click({download:"01"});assert.equal(state.downloadProgress,null);assert.equal(state.downloads.length,0);
click({download:"01"});click({confirmAccept:""});clearTimeout(downloadTimer);state.downloadProgress.done=state.downloadProgress.total-1;tickDownload();assert(state.downloads.includes("01"));assert(load("downloads",[]).includes("01"));assert(downloadButton(data[0]).includes("Downloaded"));
click({read:""});assert(state.reading);state.chrome=true;render();assert($("#app").innerHTML.includes("reader-heart"));
const favoriteBefore=state.favorites.includes("01");click({fav:"01"});assert.equal(state.favorites.includes("01"),!favoriteBefore);
click({mode:"scroll"});assert(settings.vertical);assert(load("settings",{}).vertical);click({back:""});click({read:""});assert(state.vertical);
click({back:""});click({back:""});state.blockedTags=[data[0].tags[0]];render();assert(downloadsMarkup().includes("Hidden hentai"));assert(!downloadsMarkup().includes('data-open="01"'));
const savedPage26=state.positions["01"];deleteDownload("01");click({confirmAccept:""});assert(!state.downloads.includes("01"));assert.equal(state.favorites.includes("01"),!favoriteBefore);assert.equal(state.positions["01"],savedPage26);
console.log("PASS: v0.26 simulated offline library, cancellation, persistence, blocked downloads, deletion, reader heart and mode");

// v0.27 — independent personal filter, actual append simulation, counters and edge Undo.
state.settingsOpen=false;state.reading=false;state.detail=null;state.tab="Home";state.personal=false;state.personalIds=[];state.personalSeen=[];state.personalLanguage="all";state.favoriteTags=[];state.blockedTags=[];state.favorites=[];state.history=[];state.positions={};state.languages=["japanese"];settings.history=true;
click({personal:""});assert(state.personal);assert.equal(new Set(state.personalIds).size,state.personalIds.length);assert($("#app").innerHTML.includes('data-personal-language="english"'));
const initialIds27=state.personalIds.slice();loadMore();assert.equal(state.limit,12);assert.deepEqual(state.personalIds,initialIds27);
click({personalLanguage:"english"});assert.equal(state.personalLanguage,"english");assert.equal(state.languages.join(","),"japanese");assert(state.personalIds.every(id=>data.find(g=>g.id===id).language==="english"));
click({personalRefresh:""});assert.equal(state.personalLanguage,"english");assert.equal(new Set(state.personalIds).size,state.personalIds.length);
state.detail="01";state.counterRows={};settings.counter=true;render();click({counterAdd:"01"});click({counterAdd:"01"});assert.equal(counterTotal(),2);assert.equal(load("counterRows",{})["01"],2);assert(!counterDetail(data[0]).includes("data-counter-minus"));click({counterMinus:"01"});assert.equal(counterTotal(),2);
state.detail=null;state.settingsOpen=true;state.settingsSection="";render();assert(settingsMarkup().includes("Statistics"));assert(!settingsMarkup().includes("Gallery layout</div>"));click({settingsSection:"Statistics"});assert(settingsMarkup().includes("Fap counter"));assert(settingsMarkup().includes("Hentai started"));assert(settingsMarkup().includes("Most fapped"));click({settingsSection:"Most fapped"});assert(settingsMarkup().includes("The Last Lantern"));click({back:""});assert.equal(state.settingsSection,"Statistics");click({back:""});assert.equal(state.settingsSection,"");click({back:""});assert(!state.settingsOpen);
state.detail="01";settings.vertical=false;click({read:""});state.chrome=true;savePage(5);render();click({jump:String(data[0].pages-1),arrow:"last"});assert.equal(state.page,data[0].pages-1);assert($("#app").innerHTML.includes("data-undo-edge"));click({undoEdge:""});assert.equal(state.page,5);assert.equal(state.positions["01"],5);
state.reading=false;state.detail=null;state.tab="Tags";state.savedTagView="favorites";assert(tagSearchMarkup().includes("Search favorite tags"));state.savedTagView="blocked";assert(tagSearchMarkup().includes("Search blocked tags"));
console.log("PASS: v0.27 personal pagination and independent language, local counters, settings navigation, saved-tag hints and edge Undo");

// v0.28 — bookmarks and hide rules are independent of history and favorites.
state.hiddenIds=[];state.bookmarks={};state.bookmarkOpen=false;state.bookmarkGallery=null;
state.savedTagView="favorites";state.favoriteTags=["fantasy","adventure"];state.tagQuery="";state.tagSort="name";
assert(!tagRowsMarkup().includes("tag-letter-section"));assert(tagRowMarkup("fantasy").includes("saved-tagrow"));
state.savedTagView="blocked";state.blockedTags=["fantasy"];assert(tagRowMarkup("fantasy").includes("Unblock"));assert(!tagRowMarkup("fantasy").includes("data-tag-star"));
state.blockedTags=[];state.settingsOpen=false;state.tab="Favorites";state.detail="01";state.reading=false;settings.history=false;
click({read:""});savePage(5);assert($("#app").innerHTML.includes("data-toggle-bookmark"));click({toggleBookmark:""});assert(!state.bookmarkOpen);assert.deepEqual(marks(data[0]),[5]);assert.deepEqual(load("bookmarks",{})["01"],[5]);
state.reading=false;state.detail=null;click({libraryView:"bookmarks"});assert(bookmarksMarkup().includes("Pages 6"));
click({showBookmarks:"01"});click({bookmarkJump:"5"});assert.equal(state.page,5);assert(state.reading);
state.reading=false;state.detail=null;state.favorites=["01"];state.downloads=["01"];hideGallery("01");
assert(!allowed(data[0]));assert(!grid([data[0]]).includes(data[0].title));assert(!bookmarksMarkup().includes(data[0].title));assert(!personalPick().some(g=>g.id==="01"));assert(state.favorites.includes("01"));assert(state.downloads.includes("01"));assert.deepEqual(marks(data[0]),[5]);assert(hiddenMarkup().includes(data[0].title));
click({unhide:"01"});assert(allowed(data[0]));assert(bookmarksMarkup().includes(data[0].title));
state.detail="01";state.expandedTags=false;assert(detailSection("tag","Tags",["one","two","three","four","five"]).includes("Show 1 more"));assert(!detailSection("tag","Tags",["one","two","three","four","five"]).includes('data-detail-value="five"'));
{const previousTab=state.tab,previousPersonal=state.personal;state.tab="Home";state.personal=true;assert(!galleryHeaderActions().includes("data-personal-refresh"));assert(personalRefreshMarkup().includes("data-personal-refresh"));assert(personalBar().includes("🇬🇧 EN"));state.tab=previousTab;state.personal=previousPersonal;}
console.log("PASS: v0.28 saved tag layout, independent bookmark restore, hidden hentai and retained user data, compact For you");
// v0.29: explicit Home exit, reuse a matching feed, direct tag vs advanced origin,
// separate storage menu and non-destructive simulated cache action.
state.tab="Home";state.settingsOpen=false;state.detail=null;state.reading=false;state.personal=false;state.personalIds=[];state.personalLanguage="all";state.personalProfileKey=null;
state.favoriteTags=["fantasy"];state.blockedTags=[];state.hiddenIds=[];state.history=[];state.favorites=[];state.positions={};
click({personal:""});assert(state.personal);const cached29=state.personalIds.slice();
click({tab:"Home"});assert(!state.personal);assert(!$("#app").innerHTML.includes("<small>Popular</small>"));assert(!$("#app").innerHTML.includes("data-personal-refresh"));
click({personal:""});assert.deepEqual(state.personalIds,cached29);assert(state.personal);
click({tab:"Tags"});click({filter:"fantasy"});assert.equal(state.tab,"Search");assert(!activeTags().includes("data-edit-tags"));
click({addTags:""});assert(builderMarkup().includes("builder-pair"));click({showResults:""});assert(activeTags().includes("data-edit-tags"));
state.settingsOpen=true;state.settingsSection="";render();assert(settingsMarkup().includes('data-settings-section="Hidden hentai"'));assert(settingsMarkup().includes('data-settings-section="Data & storage"'));
state.settingsSection="Data & storage";state.downloads=["01"];state.favorites=["01"];state.bookmarks={"01":[3]};render();click({clearCache:""});assert.deepEqual(state.downloads,["01"]);assert.deepEqual(state.favorites,["01"]);assert.deepEqual(state.bookmarks["01"],[3]);
assert(lockMarkup().includes(lockIcon));assert.notEqual(lockIcon,approvedIcon);
click({manageDownloads:""});assert.equal(state.tab,"Favorites");assert(state.downloadsOpen);
console.log("PASS: v0.29 Home/For you reuse, simple vs advanced Edit, flat builder, dedicated storage, simulated cache isolation and transparent lock mark");
// v0.30: choosing a tag closes the transient search, not the builder or filters.
state.settingsOpen=false;state.detail=null;state.reading=false;state.tab="Search";state.include=[];state.exclude=[];state.blockedTags=[];state.min=5;state.max=50;
openBuilder();state.tagQuery="fant";state.browseAll=true;render();
click({include:"fantasy"});assert(state.builderReturn);assert.equal(state.tagQuery,"");assert(!state.browseAll);assert(state.include.includes("fantasy"));assert.equal(state.min,5);assert.equal(state.max,50);
state.tagQuery="dram";state.browseAll=true;render();click({tagStar:"drama"});assert.equal(state.tagQuery,"dram");assert(state.browseAll);
click({exclude:"drama"});assert(!state.browseAll);assert.equal(state.tagQuery,"");assert(state.exclude.includes("drama"));assert(state.include.includes("fantasy"));
click({showResults:""});assert.equal(state.tab,"Search");assert(state.include.includes("fantasy"));assert(state.exclude.includes("drama"));
// Bookmark directly, remove directly, and choose individual stored pages inline.
state.detail="01";state.blockedTags=[];state.bookmarks={};state.bookmarkOpen=false;beginReading();savePage(3);render();
click({toggleBookmark:""});assert.deepEqual(marks(data[0]),[3]);assert(!state.bookmarkOpen);assert(!$("#app").innerHTML.includes("bookmark-dialog"));assert($("#app").innerHTML.includes('aria-pressed="true" data-toggle-bookmark'));
click({toggleBookmark:""});assert.deepEqual(marks(data[0]),[]);
click({toggleBookmark:""});state.reading=false;state.detail=null;state.tab="Favorites";click({libraryView:"bookmarks"});click({showBookmarks:"01"});assert(bookmarksMarkup().includes("Page 4"));assert(bookmarksMarkup().includes("inline-bookmarks"));assert(!bookmarksMarkup().includes('role="dialog"'));click({bookmarkJump:"3"});assert.equal(state.page,3);
state.reading=false;state.detail=null;state.settingsOpen=true;state.settingsSection="Data & storage";state.downloads=["01"];state.previewCacheCleared=false;render();assert(storageMarkup().includes("storage-rail"));assert(storageMarkup().includes('class="cache"'));click({clearCache:""});assert(state.previewCacheCleared);assert(state.downloads.includes("01"));
deleteDownload("01");assert(pendingConfirmation);click({confirmCancel:""});assert(state.downloads.includes("01"));assert(!pendingConfirmation);
console.log("PASS: v0.30 tag picker reset, direct bookmark toggle and inline page jump, storage isolation and confirmation cancellation");

// v0.31: shared language presentation, creator stars, independent collection membership.
state.settingsOpen=false;state.settingsSection="";state.detail=null;state.reading=false;state.tab="Home";state.personal=false;
state.hiddenIds=[];state.blockedTags=[];state.favoriteTags=[];state.homeLanguage="all";state.personalLanguage="all";render();
click({homeLanguage:"japanese"});assert.equal(state.homeLanguage,"japanese");assert.equal(state.personalLanguage,"all");
assert($("#app").innerHTML.includes('data-home-language="japanese"'));assert(!$("#app").innerHTML.includes('data-open="01"'));
const creatorGallery=data.find(g=>g.artist);const token="artist:"+creatorGallery.artist;
state.detail=creatorGallery.id;render();click({creatorStar:token});assert(state.favoriteTags.includes(token));assert(creatorRow("artist","Artist",[creatorGallery.artist]).includes('aria-pressed="true"'));
state.detail=null;state.tab="Tags";click({savedTagMenu:"favorites"});assert(!matchingTags().includes(token));assert(!tagSearchMarkup().includes("Search favorite artists"));
state.tab="Favorites";state.downloadsOpen=false;state.collectionsOpen=false;state.bookmarksOpen=false;render();assert($("#app").innerHTML.includes('data-creator-kind="artist"')&&$("#app").innerHTML.includes('data-creator-kind="group"'));click({creatorKind:"artist"});assert(creatorTokens("artist").includes(token));assert(creatorRows().includes(creatorGallery.artist));assert($("#app").innerHTML.includes("Search favorite artists"));
click({back:""});assert.equal(state.creatorView,null);click({creatorKind:"artist"});
assert(previewReason(creatorGallery).includes(creatorGallery.artist));click({creatorStar:token});assert(!state.favoriteTags.includes(token));
state.creatorView=null;state.tab="Favorites";state.collections=[];state.favorites=["01"];state.downloads=["02"];state.positions={"01":4};
click({libraryView:"collections"});click({newCollection:""});$("#collection-name").value="First";click({collectionSave:""});
click({newCollection:""});$("#collection-name").value="Second";click({collectionSave:""});assert.equal(state.collections.length,2);
const [a,b]=state.collections;click({addCollection:"01"});click({collectionToggle:a.id});click({collectionToggle:b.id});click({collectionSave:""});
assert(state.collections.every(c=>c.ids.includes("01")));assert.equal(state.favorites.join(","),"01");assert.equal(state.downloads.join(","),"02");assert.equal(state.positions["01"],4);
state.hiddenIds=["01"];assert.equal(collectionRows(a).length,0);state.hiddenIds=[];assert.equal(collectionRows(a).length,1);
click({openCollection:a.id});click({removeCollection:"01"});assert(!a.ids.includes("01"));assert(b.ids.includes("01"));
click({collectionBack:""});openHeldTarget({dataset:{openCollection:b.id}});assert($("#app").innerHTML.includes("Rename collection"));click({renameCollection:b.id});$("#collection-name").value="Renamed";click({collectionSave:""});assert.equal(b.name,"Renamed");
openHeldTarget({dataset:{openCollection:b.id}});click({deleteCollection:b.id});click({confirmAccept:""});assert.equal(state.collections.length,1);assert(state.favorites.includes("01"));
state.detail="01";render();openHeldTarget({dataset:{}});assert($("#app").innerHTML.includes('data-add-collection="01"'));assert(!$("#app").innerHTML.includes('data-menu-details="01"'));click({menuClose:""});assert.equal(state.menu,null);
state.reading=true;openHeldTarget({dataset:{}});assert.equal(state.menu,null);state.reading=false;state.detail=null;
console.log("PASS: v0.32 creator locations, detail long press, collection actions, hidden visibility and non-destructive removal");


// v0.34 — Reset is transactional and includes Advanced search.
state.tab="Search";state.detail=null;state.settingsOpen=false;state.filtersOpen=false;state.include=["fantasy"];state.exclude=["drama"];state.advancedSearch=true;state.languages=["english"];state.min=20;state.max=50;render();
click({filters:""});click({resetFilters:""});assert.equal(state.include.length,1);click({filters:""});assert.equal(state.include.length,1);
click({filters:""});click({resetFilters:""});click({applyFilters:""});assert.deepEqual(state.include,[]);assert.deepEqual(state.exclude,[]);assert.equal(state.advancedSearch,false);assert.equal(state.min,0);assert.equal(state.max,1000);
assert.deepEqual(languageOptions.map(x=>x[0]),["all","japanese","chinese","english"]);
assert(searchLanguages().indexOf('data-search-language="japanese"')<searchLanguages().indexOf('data-search-language="english"'));
state.settingsOpen=true;state.settingsSection="Display & reader";render();assert(settingsMarkup().includes('data-value="1"'));assert(settingsMarkup().includes("Reading controls"));
click({choice:"columns",value:"1"});assert.equal(settings.columns,1);assert(grid(data).includes('grid one'));
state.settingsOpen=false;state.tab="Tags";state.builderReturn=null;state.browseAll=false;state.savedTagView=null;state.tagQuery="";render();assert(tagBrowserMarkup().includes("center-tag-overview"));
console.log("PASS: v0.34 reset/cancel transaction, language order, one-column gallery and centered menus");
state.tab="History";state.detail=null;state.history=["01","02"];state.positions={"01":7,"02":4};state.favorites=["01"];state.downloads=["01"];state.bookmarks={"01":[3]};state.collections=[{id:"t",name:"Test",ids:["01"]}];state.menu="01";render();
assert(quickMenu(data[0]).includes("Remove from history"));
click({removeHistory:"01"});click({confirmCancel:""});assert(state.history.includes("01"));assert.equal(state.positions["01"],7);
click({removeHistory:"01"});click({confirmAccept:""});assert.deepEqual(state.history,["02"]);assert.equal(state.positions["01"],undefined);assert.equal(state.positions["02"],4);
assert(state.favorites.includes("01"));assert(state.downloads.includes("01"));assert.deepEqual(state.bookmarks["01"],[3]);assert(state.collections[0].ids.includes("01"));
state.settingsOpen=true;state.settingsSection="Display & reader";assert(settingsMarkup().includes("Volume buttons turn pages"));assert(settingsMarkup().includes("Trim white margins"));assert(settingsMarkup().includes("Tap zones"));assert(!settingsMarkup().includes("Left zone"));
settings.tapZones=true;settings.volumePaging=true;settings.trimMargins=true;assert(settingsMarkup().includes("Left zone"));assert(settingsMarkup().includes("Right zone"));assert(pageMarkup(data[0],0).includes("trimmed-preview"));
state.vertical=false;state.zoom=false;settings.rtl=false;settings.tapLeft="AUTO";settings.tapRight="AUTO";
assert.equal(tapAction(.1),"PREVIOUS");assert.equal(tapAction(.9),"NEXT");assert.equal(tapAction(.5),"CONTROLS");
settings.rtl=true;assert.equal(tapAction(.1),"NEXT");assert.equal(tapAction(.9),"PREVIOUS");settings.tapRight="NONE";assert.equal(tapAction(.9),"NONE");
state.zoom=true;assert.equal(tapAction(.9),"CONTROLS");state.zoom=false;settings.tapZones=false;assert.equal(tapAction(.1),"CONTROLS");
console.log("PASS: v0.34 history removal with cancellation, protected saved data, tap zones, trim preview, volume preference");


// v0.36: global column cycle, reset surviving failed Random, increment-only counter.
state.settingsOpen=false;state.reading=false;state.detail=null;state.tab="Search";state.filtersOpen=false;state.query="impossible match";state.include=["fantasy"];state.exclude=["drama"];state.advancedSearch=true;
click({filters:""});click({resetFilters:""});click({random:""});assert(state.filtersOpen);assert(draftResetTags);assert.equal(state.include.length,1);click({applyFilters:""});assert.equal(state.include.length,0);assert.equal(state.exclude.length,0);assert(!state.advancedSearch);
state.tab="Home";state.query="";state.personal=false;state.limit=6;settings.columns=1;render();
for(const expected of [2,3,4,1]){click({galleryCycle:""});assert.equal(settings.columns,expected);assert.equal(state.limit,6);assert.equal(load("settings",{}).columns,expected);assert.equal(relatedLayout(6,expected).columns,expected)}
assert(galleryCycleMarkup(1).match(/<rect /g).length===1);assert(galleryCycleMarkup(4).match(/<rect /g).length===4);
state.detail="01";state.counterRows={};settings.counter=true;render();assert(counterDetail(data[0]).includes("counter-spray"));assert.equal((counterDetail(data[0]).match(/class="spray-dot"/g)||[]).length,3);
click({counterAdd:"01"});assert.equal(counterTotal(),1);click({counterMinus:"01"});assert.equal(counterTotal(),1);
state.detail=null;state.settingsOpen=true;state.settingsSection="Statistics";render();assert(settingsMarkup().includes("counter-stats-icon"));click({counterReset:""});click({confirmAccept:""});assert.equal(counterTotal(),0);
assert(searchTop().includes("Close search"));
// v0.37 header, Home tabs, Latest, responsive tag cards, retained settings.
state.settingsOpen=false;state.detail=null;state.tab="Home";state.personal=false;render();
let homeUi=$("#app").innerHTML;assert.equal((homeUi.match(/data-gallery-cycle/g)||[]).length,1);
assert(homeUi.indexOf("data-gallery-cycle")<homeUi.indexOf("data-search-focus"));
assert(homeUi.indexOf("data-search-focus")<homeUi.indexOf("data-settings"));
assert(homeUi.includes("boxed-cycle"));assert(!homeUi.includes("data-personal-refresh"));
assert(!homeUi.includes('data-feed="latest"'));assert.equal(Object.values(homeTabs).join("|"),"Today|Weekly|Monthly|All time");
assert(homeUi.indexOf("data-gallery-cycle")<homeUi.indexOf('data-home-language'));
state.personal=true;render();assert.equal(($("#app").innerHTML.match(/data-gallery-cycle/g)||[]).length,1);
assert(!galleryHeaderActions().includes("data-personal-refresh"));assert(personalRefreshMarkup().includes("floating-refresh"));assert.equal(($( "#app").innerHTML.match(/data-personal-refresh/g)||[]).length,1);assert(homeTabsMarkup().includes("For you ✦"));
assert(!personalBar().includes("data-gallery-cycle"));assert(!$("#app").innerHTML.includes("<small>For you</small>"));
state.personal=false;state.tab="Favorites";state.creatorView=null;state.collectionsOpen=false;state.bookmarksOpen=false;state.downloadsOpen=false;render();
assert.equal(($("#app").innerHTML.match(/data-gallery-cycle/g)||[]).length,1);
assert(!favoriteSortMarkup().includes("data-gallery-cycle"));assert(tagOverviewMenus().includes("tag-grouped-menu"));
state.tab="Tags";state.browseAll=false;state.savedTagView=null;state.tagQuery="";state.builderReturn=null;render();
assert(tagOverviewMenus().includes("latest-divider"));assert(tagOverviewMenus().includes("data-latest"));
state.feed="weekly";settings.columns=3;click({latest:""});assert.equal(state.tab,"Latest");assert($("#app").innerHTML.includes("<small>Latest releases</small>"));
assert(nav().includes('class="nav on" data-tab="Tags"'));assert(!$("#app").innerHTML.includes("data-feed="));
click({homeLanguage:"english"});assert.equal(state.homeLanguage,"english");assert.equal(settings.columns,3);
click({searchFocus:""});assert.equal(state.tab,"Search");click({searchClose:""});assert.equal(state.tab,"Latest");
click({latestBack:""});assert.equal(state.tab,"Tags");assert.equal(state.feed,"weekly");assert.equal(settings.columns,3);
assert(startupMarkup().includes("startup-outline"));assert(startupMarkup().includes(lockIcon));assert(!startupMarkup().includes("turning-page"));

state.settingsOpen=true;state.settingsSection="";render();
assert(settingsMarkup().includes("Display & reader"));assert(!settingsMarkup().includes('data-settings-section="Appearance"'));assert(!settingsMarkup().includes('data-settings-section="Reader"'));
state.settingsSection="Display & reader";render();assert(settingsMarkup().includes("Gallery layout"));assert(settingsMarkup().includes("Trim white margins"));
console.log("PASS: v0.37 Home header and tabs, Latest navigation, language order, Favorites, tag cards, Soft Pulse and merged settings");
console.log("PASS: v0.36 failed Random reset, global gallery cycle, B icon, increment-only counter and confirmed reset");

// v0.38: merged routes, existing actions, Soft Rose and scoped floating refresh.
state.settingsOpen=true;state.settingsSection="";render();
assert(settingsMarkup().includes('data-settings-section="Statistics"'));
assert(settingsMarkup().includes('data-settings-section="Data & storage"'));
for(const retired of ["Reading statistics","Fap counter","Storage & cache","Backup"])assert(!settingsMarkup().includes('data-settings-section="'+retired+'"'));
state.settingsSection="Statistics";assert(settingsMarkup().includes("Hentai started"));assert(settingsMarkup().includes("Total count"));
state.settingsSection="Data & storage";assert(settingsMarkup().includes("storage-rail"));assert(settingsMarkup().includes("Export backup"));assert(settingsMarkup().includes("Import backup"));
state.settingsOpen=false;state.settingsSection="";state.tab="Search";state.personal=true;render();assert(!personalRefreshMarkup());assert(searchTop().includes("filter-trigger"));
state.tab="Home";state.personal=false;assert(!personalRefreshMarkup());state.personal=true;assert(personalRefreshMarkup().includes('aria-label="Refresh"'));
console.log("PASS: v0.38 merged settings, floating refresh and unchanged search actions");

// v0.39: Design B is scoped to the catalogue header; existing actions remain.
for(const tab of ["Home","Latest"]){
    state.tab=tab;state.personal=false;
    const markup=header("nReader");
    assert(markup.includes('class="header-actions boxed-actions"'));
    for(const action of ["data-gallery-cycle","data-search-focus","data-settings"])assert.equal((markup.match(new RegExp(action,"g"))||[]).length,1);
}
state.tab="Tags";assert(header("Tags").includes("boxed-actions"));assert(!header("Tags").includes("data-gallery-cycle"));
state.tab="Home";assert(!header("Details",true).includes("boxed-actions"));
console.log("PASS: v0.39 shared catalogue header actions with scoped Design B");

// v0.41 — Favorites/History show one header gallery cycle only on gallery views.
state.settingsOpen=false;state.detail=null;state.reading=false;state.builderReturn=null;state.creatorView=null;state.tab="Favorites";
const assertHeaderCycle=(count)=>{
    render();
    const markup=$("#app").innerHTML;
    assert.equal((markup.match(/data-gallery-cycle/g)||[]).length,count);
    assert(markup.includes('class="header-actions boxed-actions"'));
    assert(markup.includes('data-search-focus'));assert(markup.includes('data-settings'));
    if(count){assert(markup.indexOf("data-gallery-cycle")<markup.indexOf("data-search-focus"));assert(markup.indexOf("data-search-focus")<markup.indexOf("data-settings"));}
};
state.collectionsOpen=false;state.bookmarksOpen=false;state.downloadsOpen=false;assertHeaderCycle(1);
assert(!favoriteSortMarkup().includes("data-gallery-cycle"));
state.downloadsOpen=true;assertHeaderCycle(1);state.downloadsOpen=false;
state.bookmarksOpen=true;assertHeaderCycle(0);state.bookmarksOpen=false;
state.collectionsOpen=true;state.collectionId=null;assertHeaderCycle(0);
state.collections.push({id:"header-test",name:"Header test",ids:[]});state.collectionId="header-test";assertHeaderCycle(1);
state.collectionId="missing";assertHeaderCycle(0);state.collectionId=null;state.collectionsOpen=false;state.collections=state.collections.filter(c=>c.id!=="header-test");
state.creatorView="artist";assert(!header("Favorite artists",true).includes("data-gallery-cycle"));state.creatorView=null;
state.tab="History";assertHeaderCycle(1);
state.tab="Home";state.personal=false;assertHeaderCycle(1);
console.log("PASS: v0.41 no duplicate gallery controls in Favorites, downloads, collections or History and none on non-gallery registers");

// v0.42: independent column membership, singular count, filter reset and stable layout.
state.tab="Search";state.query="fantasy";state.sort="weekly";state.languages=["english"];state.min=10;state.max=50;state.hideCompleted=true;state.include=["adventure"];state.exclude=["mystery"];state.advancedSearch=true;state.includeOpen=true;state.excludeOpen=true;
let v42builder=builderMarkup();
assert(v42builder.indexOf('data-selection="include"')<v42builder.indexOf('data-remove="adventure"'));
assert(v42builder.indexOf('data-remove="adventure"')<v42builder.indexOf('data-selection="exclude"'));
assert(v42builder.indexOf('data-selection="exclude"')<v42builder.indexOf('data-remove="mystery"'));
state.excludeOpen=false;assert(!builderMarkup().includes('data-remove="mystery"'));state.exclude=[];
assert(builderActionsMarkup().includes("Show results (1 tag)"));
assert(activeTags().includes("data-search-reset"));assert(activeTags().includes("data-edit-tags"));assert(searchTop().includes("boxed-cycle"));assert(!activeTags().includes("boxed-cycle"));
state.blockedTags=["comedy"];render();assert.equal(($("#app").innerHTML.match(/data-gallery-cycle/g)||[]).length,1);
click({searchReset:""});assert.equal(state.query,"fantasy");assert.equal(state.sort,"weekly");assert.equal(state.languages.length,0);assert.equal(state.include.length,0);assert.equal(state.exclude.length,0);assert.equal(state.min,0);assert.equal(state.max,1000);assert(!state.hideCompleted);assert(!state.advancedSearch);assert.deepEqual(state.blockedTags,["comedy"]);assert(!activeTags().includes("data-search-reset"));assert(searchTop().includes("data-gallery-cycle"));assert(!activeTags().includes("data-gallery-cycle"));
for(const c of [1,2,3,4])for(let available=0;available<=8;available++){const l=relatedLayout(available,c);assert.equal(l.count,available>=6?6:available>=4?4:available);assert.equal(l.columns,c)}
console.log("PASS: v0.42 independent selections, reset preserves query/sort/blocked tags, one boxed cycle and four/six recommendations");

// v0.43: all approved UI-only changes.
state.tab="Search";state.query="";state.include=[];state.exclude=[];state.languages=[];state.hideCompleted=false;state.min=0;state.max=1000;
assert.equal(activeTags(),"");const top43=searchTop();
assert(top43.indexOf('id="query"')<top43.indexOf("data-gallery-cycle"));assert(top43.indexOf("data-gallery-cycle")<top43.indexOf("data-filters"));
state.languages=["english"];assert(activeTags().includes("data-search-reset"));assert(!activeTags().includes("data-toggle-tags"));
state.tab="Home";state.personal=false;assert(header("nReader").includes("home-header"));assert(!header("nReader").includes("<small>Popular"));
state.personal=true;assert(!header("nReader").includes("<small>For you"));
state.tab="Tags";const tags43=tagOverviewMenus();assert(tags43.indexOf("tag-grouped-menu")<tags43.indexOf("data-browse-tags"));assert(tags43.indexOf("data-latest")>tags43.indexOf("latest-divider"));
assert(tags43.includes('data-saved-tag-menu="favorites"'));assert(tags43.includes('data-saved-tag-menu="blocked"'));
assert(counterDetail(data[0]).includes("translate(71.5 5) rotate(90) scale(0.55)"));
assert.equal((counterDetail(data[0]).match(/class="spray-dot"/g)||[]).length,3);
console.log("PASS: v0.43 single top search cycle, no empty tag row, grouped Tags, clean Home header and preserved counter particles");
// v0.44: grouped trend, direct Advanced search and period-aware navigation.
state.tab="Tags";state.savedTagView=null;state.browseAll=false;state.builderReturn=null;state.tagQuery="";state.blockedTags=[];state.hiddenIds=[];render();
const menu44=tagOverviewMenus();
assert(menu44.indexOf("data-browse-tags")<menu44.indexOf('data-saved-tag-menu="trending"'));
assert(menu44.indexOf('data-saved-tag-menu="trending"')<menu44.indexOf('data-saved-tag-menu="favorites"'));
assert(menu44.indexOf("data-tags-advanced")<menu44.indexOf("data-latest"));
assert(!menu44.includes("menu-count"));
click({tagsAdvanced:""});assert(state.builderReturn);click({builderBack:""});assert.equal(state.tab,"Tags");assert(!state.builderReturn);
click({tagsAdvanced:""});enterSearch();assert.equal(state.searchReturn,"Tags");closeSearch();assert.equal(state.tab,"Tags");
click({savedTagMenu:"trending"});assert(header("Tags").includes("Trending tags"));assert(!header("Tags").includes('id="tag-query"'));
assert(trendingMarkup().includes("data-trending-feed"));click({trendingFeed:"weekly"});assert.equal(state.trendingFeed,"weekly");
const trends=demoTrendingRows();assert(trends.every(r=>r.n>=2&&r.delta>0));
if(trends.length){click({trendingTag:trends[0].tag});assert.equal(state.tab,"Search");assert.equal(state.sort,"weekly");closeSearch();assert.equal(state.savedTagView,"trending")}
click({browseBack:""});assert.equal(state.savedTagView,null);
console.log("PASS: v0.44 clean Tags, direct builder return, demo trends and search return");
assert(trendingMarkup().includes("Tag frequency in the selected period compared with All time"));
assert(trendingMarkup().includes("pp = percentage points."));
assert.equal((previewTagSkeleton(true,false).match(/preview-tag-skeleton-row/g)||[]).length,8);
assert(previewTagSkeleton(true,false).includes("trend"));
assert(previewTagSkeleton(false,true).includes("builder"));
console.log("PASS: v0.45 shared tag skeleton markup and percentage-point copy");


// v0.46: history privacy invalidation retains unrelated data.
state.settingsOpen=true;state.settingsSection="Privacy";state.personal=true;
state.personalIds=["01"];state.personalSeen=["02"];state.personalProfileKey="old";
const beforePrivacyFavorites=state.favorites.slice();
const beforePrivacyHistory=state.history.slice();
invalidateHistoryRecommendations();
assert.deepEqual(state.personalIds,[]);assert.deepEqual(state.personalSeen,[]);assert.equal(state.personalProfileKey,null);
assert.deepEqual(state.history,beforePrivacyHistory);assert.deepEqual(state.favorites,beforePrivacyFavorites);
assert(settingsMarkup().includes("Existing data is kept."));
assert(settingsMarkup().includes("Android 13 and later"));
console.log("PASS: v0.46 privacy controls and recommendation invalidation");

`,ctx)
