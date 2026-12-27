'use client';
import Link from 'next/link';
import {Heart,ShoppingBag,ArrowRight,PackageOpen,RefreshCw,ImageOff} from 'lucide-react';
import {Product,canBuy,money,statusLabel} from '@/lib/api';
import {useStore} from './providers';
import {ReactNode,useState} from 'react';
export function Empty({title,children,action=true}:{title:string;children?:ReactNode;action?:boolean}){return <div className="empty"><PackageOpen size={48} strokeWidth={1}/><h2>{title}</h2><p>{children}</p>{action&&<Link className="button primary" href="/catalog">Перейти в каталог <ArrowRight size={18}/></Link>}</div>;}
export function Failure({error,retry}:{error:Error|null;retry:()=>unknown}){return <div className="empty error" role="alert"><h2>Не удалось загрузить данные</h2><p>{error?.message||'Проверьте соединение и попробуйте ещё раз.'}</p><button className="button secondary" onClick={()=>retry()}><RefreshCw size={18}/>Повторить</button></div>;}
export function Skeleton(){return <div className="product-grid" aria-label="Загрузка товаров" aria-busy="true">{[1,2,3,4].map(n=><div key={n} className="skeleton"/>)}</div>;}
export function ProductImage({product}:{product:Product}){return product.images?.[0]?<img key={product.images[0].imageUrl} src={product.images[0].imageUrl} alt={product.images[0].altText||product.name} loading="lazy" onError={e=>{e.currentTarget.style.visibility='hidden';}}/>:<div className="no-image"><ImageOff size={44} strokeWidth={1}/><span>Фото скоро появится</span></div>;}
export function ColorOptions({product,selected,onSelect,compact=false}:{
 product:Product;selected:Product;onSelect:(p:Product)=>void;compact?:boolean;
}){
 if(!selected.colorName)return null;
 if(!product.otherColors?.length)return <span className="single-color">Цвет — {selected.colorName}</span>;
 const options=[product,...product.otherColors].sort((a,b)=>a.id-b.id);
 return <div className={'product-colors'+(compact?' compact':'')} role="group" aria-label="Выберите цвет">
  <span aria-live="polite" className="color-caption">{!compact&&'Цвет — '}<strong>{selected.colorName}</strong></span>
  <div className="color-options">{options.map(option=>
   <button key={option.id} type="button" aria-pressed={option.id===selected.id}
    aria-label={option.colorName??option.name} title={option.colorName??option.name}
    onClick={()=>{if(option.id!==selected.id)onSelect(option);}}>
    <span style={{backgroundColor:option.colorHex??undefined}}/>
   </button>
  )}</div>
 </div>;
}

export function ProductCard({product}:{product:Product}) {
 const [colorId,setColorId]=useState<number>();
 const p=product.otherColors?.find(option=>option.id===colorId)??product;
 const store=useStore();const favorite=store.favorites.some(x=>x.id===p.id);const inCart=store.cart.some(x=>x.product.id===p.id);
 return <article className="product-card"><Link href={'/products/'+p.slug} className="product-picture"><ProductImage product={p}/><div className="badges">{p.isNew&&<span className="badge new">Новинка</span>}{p.isHit&&<span className="badge hit">Хит</span>}</div></Link>
 <div className="product-body"><span className="product-category">{p.category?.name}</span>{p.discountPercentage!==null&&<span className="badge discount">−{p.discountPercentage}%</span>}<Link className="product-title" href={'/products/'+p.slug}>{p.name}</Link><ColorOptions compact product={product} selected={p} onSelect={option=>setColorId(option.id)}/><span className={'stock '+(!canBuy(p)?'unavailable':'')}>{statusLabel(p)}</span><div className="product-bottom"><div>{p.oldPrice!==null&&p.currentPrice!==null&&p.oldPrice>p.currentPrice&&<del>{money(p.oldPrice)}</del>}<strong className="price">{money(p.currentPrice)}</strong></div><div className="card-actions"><button className={'icon-button '+(favorite?'selected':'')} aria-label={favorite?'Убрать из избранного':'В избранное'} aria-pressed={favorite} onClick={()=>store.toggleFavorite(p)}><Heart size={21} fill={favorite?'currentColor':'none'}/></button><button className="icon-button buy" disabled={!canBuy(p)||store.busy} aria-label={inCart?'Добавить ещё один товар':'В корзину'} onClick={()=>store.add(p).catch(()=>{})}><ShoppingBag size={21}/></button></div></div>{inCart&&<Link href="/cart" className="in-cart">В корзине</Link>}</div></article>;
}
