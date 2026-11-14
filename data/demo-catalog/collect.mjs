import fs from 'node:fs/promises';
const dir = new URL('./', import.meta.url);
const api='https://django-backend-production-0fe5.up.railway.app';
const result=[];
for(const category of ['holodilniki','televizory','stiralnye-mashiny']) {
 const list=JSON.parse(await fs.readFile(new URL(category+'-list.json',dir),'utf8')).results;
 const groups=Object.groupBy(list.filter(p=>p.main_image&&Number(p.price)>0),p=>p.brand_name);
 for(const items of Object.values(groups))items.sort((a,b)=>Number(a.price)-Number(b.price));
 let count=0;
 while(count<10){
  let progress=false;
  for(const items of Object.values(groups)) {
   if(count===10)break;
   const p=items.shift();if(!p)continue;progress=true;
   const d=await(await fetch(api+'/api/products/'+p.slug+'/')).json();
   if(!d.images?.length||Object.keys(d.specifications??{}).length<5)continue;
   result.push({...d,source:'https://technosila.kg/products/'+d.slug,localCategory:category});count++;
  }
  if(!progress)throw Error('Not enough products: '+category);
 }
}
await fs.writeFile(new URL('selected-source.json',dir),JSON.stringify(result,null,2));
const acList=await fs.readFile(new URL('ac-list.html',dir),'utf8');
const links=[...new Set([...acList.matchAll(/href="([^"]*i_\d+[^"?#]*)/g)].map(m=>m[1]))];
const chosen=[links[0],links[1],links[2],links[3],links[4],links[5],links[7],links[10],links[13],'/catalog/klimaticheskaya_tehnika/kondicioneri/i_16526_kondicioner_gree_airy_12_inverter'];
const decode=s=>s.replace(/<br\s*\/?>/gi,'\n').replace(/<\/p>|<\/tr>|<\/li>/gi,'\n').replace(/<[^>]+>/g,' ').replace(/&nbsp;/g,' ').replace(/&sup2;/g,'²').replace(/&sup3;/g,'³').replace(/&deg;/g,'°').replace(/&times;/g,'×').replace(/&amp;/g,'&').replace(/&quot;/g,'"').replace(/&#39;/g,"'").split('\n').map(s=>s.replace(/\s+/g,' ').trim()).filter(Boolean);
const ac=[];
for(const path of chosen){
 const source='https://kupi.kg'+path;
 const html=await(await fetch(source)).text();
 const name=decode(html.match(/<h1>([\s\S]*?)<\/h1>/i)[1])[0];
 const section=html.split('<div class="description">')[1].split('***')[0];
 const lines=decode(section).filter(s=>!s.includes('Основные характеристики'));
 const images=[...new Set([...html.matchAll(/data-fancybox="item\d+"\s+href="([^"]+)/g)].map(m=>'https://kupi.kg'+m[1].replace(/&amp;/g,'&')))];
 const price=html.match(/"price"\s*:\s*"([\d\s]+) сом/)[1].replace(/\s/g,'');
 ac.push({name,source,price,images,lines,slug:path.split('/').at(-1).replace(/^i_\d+_/,'').replaceAll('_','-')});
 console.log(name,price,JSON.stringify(lines));
}
await fs.writeFile(new URL('ac-source.json',dir),JSON.stringify(ac,null,2));
console.log('Collected',result.length,'appliances and',ac.length,'air conditioners');
