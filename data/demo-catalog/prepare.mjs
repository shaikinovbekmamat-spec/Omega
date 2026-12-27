import fs from 'node:fs/promises';
import {createRequire} from 'node:module';
import {createHash} from 'node:crypto';
const require=createRequire(import.meta.url);
const sharp=require('../../frontend/node_modules/.pnpm/sharp@0.35.5_@types+node@22.20.5/node_modules/sharp');
const dir=new URL('./',import.meta.url);
const appliances=JSON.parse(await fs.readFile(new URL('selected-source.json',dir),'utf8'));
const ac=JSON.parse(await fs.readFile(new URL('ac-source.json',dir),'utf8'));
const acSpecs=[
 {'Тип':'Настенная сплит-система','Цвет':'Белый','Компрессор':'Обычный, неинверторный','Режимы':'Охлаждение, обогрев, осушение, вентиляция','Уровень шума':'30 дБ','Хладагент':'R410A','Размеры внутреннего блока':'720 × 201 × 270 мм','Вес внутреннего блока':'7 кг','Таймер':'Есть','Пульт ДУ':'Есть'},
 {'Тип':'Настенная сплит-система','Компрессор':'Обычный, On/Off','Мощность охлаждения':'2640 Вт','Мощность обогрева':'2640 Вт','Потребление при охлаждении':'800 Вт','Потребление при обогреве':'715 Вт','Шум внутреннего блока':'24 дБ','Шум наружного блока':'53 дБ','Вес внутреннего блока':'8,5 кг','Вес наружного блока':'25 кг','Размеры внутреннего блока':'778 × 274 × 194 мм'},
 {'Тип':'Настенная сплит-система','Цвет':'Белый','Компрессор':'Обычный, On/Off','Мощность охлаждения':'3520 Вт','Мощность обогрева':'3520 Вт','Потребление при охлаждении':'1050 Вт','Потребление при обогреве':'950 Вт','Шум внутреннего блока':'26 дБ','Шум наружного блока':'55 дБ','Вес внутреннего блока':'10 кг','Вес наружного блока':'28 кг'},
 {'Тип':'Настенная сплит-система','Площадь помещения':'20 м²','Класс энергопотребления':'A','Режимы':'Охлаждение, обогрев, вентиляция, осушение','Мощность охлаждения':'2050 Вт','Мощность обогрева':'2260 Вт','Воздушный поток':'7,17 м³/мин','Хладагент':'R410A','Шум внутреннего блока':'29–37 дБ','Размеры внутреннего блока':'69 × 28,3 × 19,9 см','Вес внутреннего блока':'6,5 кг','Таймер':'Есть'},
 {'Тип':'Настенная сплит-система','Режимы':'Охлаждение, обогрев, вентиляция, осушение','Мощность охлаждения':'2500 Вт','Мощность обогрева':'2660 Вт','Воздушный поток':'480 м³/ч','Хладагент':'R410A','Шум внутреннего блока':'27–37 дБ','Wi-Fi':'Есть','Таймер':'Есть','Размеры внутреннего блока':'69 × 28,3 × 19,9 см','Вес внутреннего блока':'6,5 кг'},
 {'Тип':'Настенная сплит-система','Компрессор':'Обычный, On/Off','Площадь помещения':'До 25 м²','Мощность охлаждения':'Около 2,6 кВт','Мощность обогрева':'Около 2,9 кВт','Производительность':'9000 BTU/ч','Воздушный поток':'До 550 м³/ч','Хладагент':'R32','Класс энергопотребления':'A','Шум внутреннего блока':'21–41 дБ','Электропитание':'220–240 В, 50 Гц','Функции':'Ночной режим, таймер, самоочистка, iFeel'},
 {'Тип':'Настенная сплит-система','Компрессор':'Инверторный','Площадь помещения':'27 м²','Цвет':'Белый','Хладагент':'R32','Режимы':'Охлаждение, обогрев, осушение, вентиляция','Класс энергопотребления':'A','Размеры внутреннего блока':'70 × 28 × 20 см','Дисплей':'Есть','Функции':'Таймер, турборежим, ночной режим, самодиагностика'},
 {'Тип':'Настенная сплит-система','Компрессор':'Full DC Inverter','Площадь помещения':'До 20 м²','Мощность охлаждения':'Около 2,2 кВт','Мощность обогрева':'Около 2,3–2,4 кВт','Производительность':'7000 BTU/ч','Воздушный поток':'До 450 м³/ч','Хладагент':'R32','Шум внутреннего блока':'19–39 дБ','Wi-Fi':'Есть','Функции':'Ночной режим, таймер, iFeel, автоперезапуск'},
 {'Тип':'Настенная сплит-система','Цвет':'Белый','Площадь помещения':'25 м²','Производительность':'9000 BTU/ч','Мощность охлаждения':'2,7 кВт','Мощность обогрева':'2,7 кВт','Хладагент':'R32','Воздушный поток':'500 м³/ч','Электропитание':'220–240 В, 50 Гц','Размеры внутреннего блока':'795 × 197 × 255 мм','Вес внутреннего блока':'7,8 кг','Вес наружного блока':'20,5 кг'},
 {'Тип':'Настенная сплит-система','Компрессор':'Инверторный','Площадь помещения':'35 м²','Производительность':'12000 BTU/ч','Мощность охлаждения':'3,5 кВт','Мощность обогрева':'3,8 кВт','Класс энергопотребления':'A','Хладагент':'R32','Шум внутреннего блока':'29 дБ','Воздушный поток':'550 м³/ч','Wi-Fi':'Есть','Размеры внутреннего блока':'907 × 292 × 200 мм','Вес внутреннего блока':'10,5 кг','Режимы':'Охлаждение, обогрев, осушение, вентиляция'}
];
const products=appliances.map(p=>({name:p.name.replace(/\s+/g,' ').trim(),slug:p.slug,brand:p.brand.name,brandSlug:p.brand.slug,category:p.localCategory,price:Number(p.price),oldPrice:p.old_price?Number(p.old_price):null,specs:p.specifications,source:p.source,imageSources:p.images.slice(0,3).map(i=>i.image)}));
ac.forEach((p,i)=>{const title=p.name.replace(/^КОНДИЦИОНЕР /,'');const brand=title.split(' ')[0];products.push({name:'Кондиционер '+title,slug:p.slug,brand,brandSlug:brand.toLowerCase(),category:'kondicionery',price:Number(p.price),oldPrice:null,specs:acSpecs[i],source:p.source,imageSources:p.images.slice(0,3)});});
const q=s=>s===null?'NULL':"'"+String(s).replaceAll("'","''")+"'";
const digest=s=>createHash('sha256').update(s).digest('hex');
const uuid=s=>{const h=digest(s);return `${h.slice(0,8)}-${h.slice(8,12)}-4${h.slice(13,16)}-8${h.slice(17,20)}-${h.slice(20,32)}`;};
await fs.mkdir(new URL('images/',dir),{recursive:true});
let sql=['BEGIN;'];
const colors = {
 'holodilnik-toshiba-gr-rb572wi-pmj51':['toshiba-gr-rb572wi-pmj','Матовый белый','#EDECE7'],
 'holodilnik-toshiba-gr-rb572wi-pmj06':['toshiba-gr-rb572wi-pmj','Мокрый асфальт','#515254'],
 'holodilnik-hisense-rb440n4gwd':['hisense-rb440n4g','Белое стекло','#F5F5F1'],
 'holodilnik-hisense-rb440n4gbd':['hisense-rb440n4g','Чёрное стекло','#242426']
};
const thumbnails=[];
for(let i=0;i<products.length;i++) {
 const p=products[i];p.sku=`OMEGA-DEMO-${String(i+1).padStart(3,'0')}`;
 const model=Object.entries(p.specs).find(([k])=>k==='Модель')?.[1]??p.name.replace(/^(Холодильник|Стиральная машина|Телевизор|QLED телевизор|Кондиционер)\s+/,'').replace(p.brand+' ','').split(/ — |, /)[0];
 p.model=model;p.images=[];
 const facts=Object.entries(p.specs).filter(([k])=>!['Модель','Фирма','Производство','Страна производства'].includes(k)).slice(0,7);
 p.description=`${p.name}.\n\n${facts.map(([k,v])=>`${k}: ${v}.`).join(' ')}\n\n`+
 ({holodilniki:'При выборе места установки учитывайте размеры корпуса и пространство для открывания дверей. Подробные параметры камер, охлаждения и оснащения приведены в характеристиках.',televizory:'Перед установкой проверьте размеры экрана, тип крепления и доступные подключения. Характеристики помогут подобрать телевизор под вашу комнату и источники видео.', 'stiralnye-mashiny':'Подбирайте загрузку и программу в соответствии с типом ткани и указаниями на ярлыках одежды. Перед установкой проверьте габариты и место подключения воды и слива.',kondicionery:'Перед покупкой согласуйте подбор мощности и место монтажа со специалистом. Условия установки и стоимость монтажных работ уточняются отдельно.'}[p.category]);
 sql.push(`INSERT INTO brands(name,slug,published) VALUES(${q(p.brand)},${q(p.brandSlug)},true) ON CONFLICT DO NOTHING;`);
 sql.push(`INSERT INTO products(sku,slug,name,model_name,description,brand_id,category_id,current_price,old_price,currency,stock_status,stock_quantity,warranty_months,display_priority,is_new,is_hit,published,seo_title,seo_description) SELECT ${q(p.sku)},${q(p.slug)},${q(p.name)},${q(p.model)},${q(p.description)},b.id,c.id,${p.price},${p.oldPrice??'NULL'},'KGS','IN_STOCK',${3+i%8},12,${100-i},${i%4===0},${i%3===0},true,${q(p.name+' — Omega')},${q(p.name+'. '+facts.slice(0,2).map(([k,v])=>k+': '+v).join('. '))} FROM brands b,categories c WHERE b.slug=${q(p.brandSlug)} AND c.slug=${q(p.category)} ON CONFLICT(sku) DO NOTHING;`);
 if(colors[p.slug]){
  const [group,name,hex]=colors[p.slug];
  sql.push(`UPDATE products SET color_group=${q(group)},color_name=${q(name)},color_hex=${q(hex)} WHERE sku=${q(p.sku)} AND slug=${q(p.slug)} AND color_group IS NULL;`);
 }
 const productId=`(SELECT id FROM products WHERE sku=${q(p.sku)})`;
 // This seed only replaces children of its own explicitly identified demonstration products.
 sql.push(`DELETE FROM product_images WHERE product_id=${productId}; DELETE FROM product_attributes WHERE product_id=${productId};`);
 for(let j=0;j<p.imageSources.length;j++){
  const source=p.imageSources[j];const id=uuid(source);const file=new URL('images/'+id+'.png',dir);
  let bytes;try{bytes=await fs.readFile(file);}catch{
   const response=await fetch(source,{signal:AbortSignal.timeout(25000)});if(!response.ok)throw Error(`Image ${response.status}: ${source}`);
   bytes=await sharp(Buffer.from(await response.arrayBuffer())).rotate().resize({width:1000,height:1000,fit:'inside',withoutEnlargement:true}).png({compressionLevel:9}).toBuffer();await fs.writeFile(file,bytes);
  }
  p.images.push({id,url:'/api/v1/store/media/'+id,source});
  sql.push(`INSERT INTO media_files(id,data) VALUES(${q(id)},decode(${q(bytes.toString('hex'))},'hex')) ON CONFLICT(id) DO NOTHING;`);
  sql.push(`INSERT INTO product_images(product_id,image_url,alt_text,display_order,is_primary) VALUES(${productId},${q('/api/v1/store/media/'+id)},${q(p.name+' — фото '+(j+1))},${j},${j===0});`);
  if(j===0)thumbnails.push({input:await sharp(bytes).resize(180,140,{fit:'contain',background:'white'}).png().toBuffer(),left:(i%8)*180,top:Math.floor(i/8)*140});
 }
 let order=0;
 for(const [key,value] of Object.entries(p.specs)){
  const attrKey='demo_'+p.category+'_'+digest(key).slice(0,12);
  sql.push(`INSERT INTO attributes(attribute_key,name,category_id,value_type,is_filterable,display_order) VALUES(${q(attrKey)},${q(key)},(SELECT id FROM categories WHERE slug=${q(p.category)}),'STRING',false,${order++}) ON CONFLICT(attribute_key) DO NOTHING;`);
  sql.push(`INSERT INTO product_attributes(product_id,attribute_id,value) VALUES(${productId},(SELECT id FROM attributes WHERE attribute_key=${q(attrKey)}),${q(value)});`);
 }
 console.log(`${i+1}/40 ${p.name}: ${p.images.length} photos, ${Object.keys(p.specs).length} specifications`);
}
sql.push('COMMIT;');
await fs.writeFile(new URL('seed.sql',dir),sql.join('\n'));
await fs.writeFile(new URL('catalog.json',dir),JSON.stringify({purpose:'Presentation data; prices, stock and 12-month warranty are demonstration values. Product facts and photos sourced from linked public catalogues; confirm with supplier before selling.',createdAt:new Date().toISOString(),products},null,2));
await sharp({create:{width:1440,height:700,channels:3,background:'white'}}).composite(thumbnails).png().toFile(new URL('contact-sheet.png',dir).pathname.replace(/^\/([A-Z]:)/,'$1'));
console.log('Ready: 40 products; SQL and image contact sheet saved.');
