'use client';
import {useEffect,useRef,useState} from 'react';
import Link from 'next/link';
import {ManagedContent} from './managed-content';
import {useQuery} from '@tanstack/react-query';
import {ArrowRight,ArrowUpRight,MessageCircle,Heart,ShoppingBag,Phone,Instagram,X} from 'lucide-react';
import {api,Category,Brand,Page,Product} from '@/lib/api';
import {CategoryTile} from './category-tile';
import {ProductCard,Failure} from './ui';
import {HomeHero} from './home-hero';
import {useStore} from './providers';

function HomeContactWidget(){
 const {settings}=useStore();const [open,setOpen]=useState(false);const widgetRef=useRef<HTMLDivElement>(null);
 useEffect(()=>{if(!open)return;const closeOnOutside=(event:MouseEvent)=>{if(widgetRef.current&&!widgetRef.current.contains(event.target as Node))setOpen(false)};const closeOnEscape=(event:KeyboardEvent)=>{if(event.key==='Escape')setOpen(false)};document.addEventListener('mousedown',closeOnOutside);document.addEventListener('keydown',closeOnEscape);return()=>{document.removeEventListener('mousedown',closeOnOutside);document.removeEventListener('keydown',closeOnEscape)}},[open]);
 const phone=settings.phone?`tel:${settings.phone.replace(/[^+\d]/g,'')}`:'/info/contacts';
 const whatsapp=settings.whatsapp?'https://wa.me/'+settings.whatsapp:'/info/contacts';
 const instagram=settings.instagram||'/info/contacts';
 const instagramLabel=settings.instagram?.replace(/^https?:\/\//,'').replace(/\/$/,'')||'Не указан';
 return <div ref={widgetRef} className={'home-contact-widget '+(open?'is-open':'')}>
  {open&&<div className="home-contact-panel"><strong>Связаться с нами</strong><a href={phone} aria-label="Позвонить" title="Позвонить"><Phone size={20}/><span><small>Телефон</small><b>{settings.phone||'Не указан'}</b></span></a><a href={whatsapp} target={settings.whatsapp?'_blank':undefined} rel={settings.whatsapp?'noopener noreferrer':undefined} aria-label="WhatsApp" title="WhatsApp"><MessageCircle size={20}/><span><small>WhatsApp</small><b>{settings.whatsapp?`+${settings.whatsapp}`:'Не указан'}</b></span></a><a href={instagram} target={settings.instagram?'_blank':undefined} rel={settings.instagram?'noopener noreferrer':undefined} aria-label="Instagram" title="Instagram"><Instagram size={20}/><span><small>Instagram</small><b>{instagramLabel}</b></span></a></div>}
  <div className="home-contact-buttons"><button className="home-contact-trigger" onClick={()=>setOpen(v=>!v)} aria-expanded={open} aria-label={open?'Закрыть контакты':'Открыть контакты'}>{open?<X size={21}/>:<MessageCircle size={21}/>}</button></div>
 </div>;
}

function Shelf({title,accent,query}:{title:string;accent:string;query:string}){const {city}=useStore();const data=useQuery({queryKey:['shelf',city,query],queryFn:()=>api<Page<Product>>('/store/products?'+query,{city})});if(!data.data?.content.length)return null;return <section className="section"><div className="section-heading"><h2>{title} <em>{accent}</em></h2><Link href={'/catalog?'+query}>Показать все <ArrowRight size={18}/></Link></div><div className="product-shelf">{data.data.content.slice(0,8).map(p=><ProductCard key={p.id} product={p}/>)}</div></section>;}
export function Home(){
 const categories=useQuery({queryKey:['categories'],queryFn:()=>api<Category[]>('/store/categories')});
 const brands=useQuery({queryKey:['brands'],queryFn:()=>api<Brand[]>('/store/brands')});
 return <div className="container home">
 <HomeHero/><HomeContactWidget/>
 <div className="intro-strip"><span>Большие перемены начинаются с маленьких удобств.</span><Link href="/catalog">Найдите своё <ArrowUpRight size={19}/></Link></div>
 <Shelf title="Новые" accent="поступления" query="fresh=true&sort=new"/>
 <section className="section"><div className="section-heading"><div className="eyebrow">ВСЁ ДЛЯ ВАШЕГО ДОМА</div><h2>Категории <em>техники</em></h2><Link href="/catalog">Весь каталог <ArrowRight size={18}/></Link></div>{categories.isError?<Failure error={categories.error} retry={()=>categories.refetch()}/>:<div className="category-grid">{categories.data?.slice(0,8).map((c,i)=><CategoryTile category={c} index={i} key={c.id}/>)}</div>}</section>
 <Shelf title="Хиты" accent="продаж" query="hit=true"/>
 {!!brands.data?.length&&<section className="section"><div className="section-heading"><h2>Популярные <em>бренды</em></h2><Link href="/catalog">Показать все <ArrowRight size={18}/></Link></div><div className="brand-grid">{brands.data.map(b=><Link key={b.id} href={'/catalog?brand='+b.id}>{b.logoUrl?<img src={b.logoUrl} alt={b.name} loading="lazy"/>:<strong>{b.name}</strong>}</Link>)}</div></section>}
 <ManagedContent part="benefits"/><section className="how-to section"><div><span className="eyebrow">ПРОСТОЙ ПУТЬ К ПОКУПКЕ</span><h2>Выбираете вы.<br/><em>Помогаем мы.</em></h2><p>Без оплаты на сайте. Всё важное<br/>обсудите с менеджером в WhatsApp.</p></div><div className="steps">{[{icon:Heart,title:'Найдите своё',text:'Сравните характеристики и сохраните понравившуюся технику в избранное.'},{icon:ShoppingBag,title:'Соберите корзину',text:'Укажите количество. Стоимость товаров проверим перед оформлением.'},{icon:MessageCircle,title:'Обсудите детали',text:'Откройте подготовленное сообщение и отправьте его менеджеру.'}].map((s,i)=><div className="step" key={s.title}><span className="step-icon"><s.icon size={23}/></span><div><small>0{i+1}</small><h3>{s.title}</h3><p>{s.text}</p></div></div>)}</div></section>
 </div>;
}
