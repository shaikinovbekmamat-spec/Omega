'use client';
import Link from 'next/link';
import {ManagedContent} from './managed-content';
import {useQuery} from '@tanstack/react-query';
import {ArrowRight,ArrowUpRight,MessageCircle,Heart,ShoppingBag} from 'lucide-react';
import {api,Category,Brand,Page,Product} from '@/lib/api';
import {CategoryIcon} from './shell';
import {ProductCard,Failure} from './ui';
import {HomeHero} from './home-hero';

function Shelf({title,accent,query}:{title:string;accent:string;query:string}){const data=useQuery({queryKey:['shelf',query],queryFn:()=>api<Page<Product>>('/store/products?'+query)});if(!data.data?.content.length)return null;return <section className="section"><div className="section-heading"><h2>{title} <em>{accent}</em></h2><Link href={'/catalog?'+query}>Показать все <ArrowRight size={18}/></Link></div><div className="product-shelf">{data.data.content.slice(0,8).map(p=><ProductCard key={p.id} product={p}/>)}</div></section>;}
export function Home(){
 const categories=useQuery({queryKey:['categories'],queryFn:()=>api<Category[]>('/store/categories')});
 const brands=useQuery({queryKey:['brands'],queryFn:()=>api<Brand[]>('/store/brands')});
 return <div className="container home"><nav className="quick-categories" aria-label="Популярные категории">{categories.data?.slice(0,6).map(c=><Link key={c.id} href={'/catalog?category='+c.slug}>{c.name}</Link>)}<Link className="all-categories" href="/catalog">Весь каталог <ArrowUpRight size={16}/></Link></nav>
 <HomeHero/>
 <div className="intro-strip"><span>Большие перемены начинаются с маленьких удобств.</span><Link href="/catalog">Найдите своё <ArrowUpRight size={19}/></Link></div>
 <Shelf title="Новые" accent="поступления" query="fresh=true&sort=new"/>
 <section className="section"><div className="section-heading"><div className="eyebrow">ВСЁ ДЛЯ ВАШЕГО ДОМА</div><h2>Категории <em>техники</em></h2><Link href="/catalog">Весь каталог <ArrowRight size={18}/></Link></div>{categories.isError?<Failure error={categories.error} retry={()=>categories.refetch()}/>:<div className="category-grid">{categories.data?.slice(0,8).map((c,i)=><Link className="category-tile" href={'/catalog?category='+c.slug} key={c.id}><span className="category-index">0{i+1}</span><div className="category-visual">{c.imageUrl?<img src={c.imageUrl} alt={c.name} loading="lazy"/>:<CategoryIcon slug={c.slug} size={90}/>}</div><div><h3>{c.name}</h3><ArrowUpRight size={21}/></div></Link>)}</div>}</section>
 <Shelf title="Хиты" accent="продаж" query="hit=true"/>
 {!!brands.data?.length&&<section className="section"><div className="section-heading"><h2>Популярные <em>бренды</em></h2><Link href="/catalog">Показать все <ArrowRight size={18}/></Link></div><div className="brand-grid">{brands.data.map(b=><Link key={b.id} href={'/catalog?brand='+b.id}>{b.logoUrl?<img src={b.logoUrl} alt={b.name} loading="lazy"/>:<strong>{b.name}</strong>}</Link>)}</div></section>}
 <ManagedContent part="benefits"/><section className="how-to section"><div><span className="eyebrow">ПРОСТОЙ ПУТЬ К ПОКУПКЕ</span><h2>Выбираете вы.<br/><em>Помогаем мы.</em></h2><p>Без оплаты на сайте. Всё важное<br/>обсудите с менеджером в WhatsApp.</p></div><div className="steps">{[{icon:Heart,title:'Найдите своё',text:'Сравните характеристики и сохраните понравившуюся технику в избранное.'},{icon:ShoppingBag,title:'Соберите корзину',text:'Укажите количество. Стоимость товаров проверим перед оформлением.'},{icon:MessageCircle,title:'Обсудите детали',text:'Откройте подготовленное сообщение и отправьте его менеджеру.'}].map((s,i)=><div className="step" key={s.title}><span className="step-icon"><s.icon size={23}/></span><div><small>0{i+1}</small><h3>{s.title}</h3><p>{s.text}</p></div></div>)}</div></section>
 </div>;
}
