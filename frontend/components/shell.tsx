'use client';
import Link from 'next/link';
import {usePathname,useRouter} from 'next/navigation';
import {useEffect,useState,ReactNode} from 'react';
import {useQuery} from '@tanstack/react-query';
import {House,Search,Menu,X,ChevronDown,ChevronRight,Heart,ShoppingBag,UserRound,ArrowUp,MapPin,ArrowUpRight,Refrigerator,WashingMachine,Tv,Wind,Microwave,CookingPot,Volume2,Shirt,Flame,Package,MessageCircle,Instagram,MapPinned,Phone} from 'lucide-react';
import {api,Category,Page,Product,cities,City} from '@/lib/api';
import {useStore} from './providers';
export function CategoryIcon({slug,size=26}:{slug:string;size?:number}){const Icon=slug.includes('holod')||slug.includes('moroz')?Refrigerator:slug.includes('stiral')||slug.includes('sushil')?WashingMachine:slug.includes('telev')?Tv:slug.includes('kond')?Wind:slug.includes('kuhon')?Microwave:slug.includes('audio')?Volume2:slug.includes('odezh')?Shirt:slug.includes('plit')?Flame:slug.includes('melk')?CookingPot:Package;return <Icon size={size} strokeWidth={1.3}/>;}
function FloatingContacts({settings}:{settings:{phone?:string;whatsapp?:string;instagram?:string}}){
 const [open,setOpen]=useState(false);
 const phoneHref=settings.phone?`tel:${settings.phone.replace(/[^+\d]/g,'')}`:'';
 return <div className={'floating-contacts '+(open?'is-open':'')}>
  {open&&<div className="floating-contact-panel" aria-label="Контакты магазина">
   <span className="floating-contact-title">Связаться с нами</span>
   {phoneHref&&<a href={phoneHref}><Phone size={18}/><span>Позвонить</span></a>}
   {settings.whatsapp&&<a href={'https://wa.me/'+settings.whatsapp} target="_blank" rel="noopener noreferrer"><MessageCircle size={18}/><span>WhatsApp</span></a>}
   {settings.instagram&&<a href={settings.instagram} target="_blank" rel="noopener noreferrer"><Instagram size={18}/><span>Instagram</span></a>}
   {!phoneHref&&!settings.whatsapp&&!settings.instagram&&<a href="/info/contacts"><MessageCircle size={18}/><span>Контакты</span></a>}
  </div>}
  <div className="floating-contact-buttons">
   <button className="floating-contact-trigger" onClick={()=>setOpen(value=>!value)} aria-expanded={open} aria-label={open?'Закрыть контакты':'Открыть контакты'}>{open?<X size={21}/>:<MessageCircle size={21}/>}</button>
   <button className="floating-back-top" onClick={()=>{window.scrollTo({top:0,behavior:'smooth'});setOpen(true)}} aria-expanded={open} aria-label="Открыть контакты и подняться наверх"><ArrowUp size={22}/></button>
  </div>
 </div>;
}
const infoLinks=[
 ['/info/delivery','Доставка и самовывоз'],
 ['/info/warranty','Гарантия и возврат'],
 ['/info/contacts','Контакты'],
] as const;

export function Shell({children}:{children:ReactNode}) {
 const {settings,cart,favorites,account,city,changeCity,busy}=useStore();const router=useRouter();const path=usePathname();
 const [menu,setMenu]=useState(false);const [search,setSearch]=useState('');const [term,setTerm]=useState('');const [focused,setFocused]=useState(false);
 const categories=useQuery({queryKey:['categories'],queryFn:()=>api<Category[]>('/store/categories')});
 useEffect(()=>{setMenu(false);setFocused(false);},[path]);
 useEffect(()=>{const timer=setTimeout(()=>setTerm(search.trim()),300);return()=>clearTimeout(timer);},[search]);
 useEffect(()=>{function key(e:KeyboardEvent){if(e.key==='Escape'){setMenu(false);setFocused(false);}}document.addEventListener('keydown',key);return()=>document.removeEventListener('keydown',key);},[]);
 const suggestions=useQuery({queryKey:['suggestions',city,term],queryFn:({signal})=>api<Page<Product>>('/store/products?q='+encodeURIComponent(term),{signal,city}),enabled:term.length>=2&&focused});
 if(path==='/admin'||path.startsWith('/admin/'))return <>{children}</>;
 function selectCity(next:City){
  if(next===city) return;
  changeCity(next);
  setMenu(false);
  setFocused(false);
  if(path.startsWith('/products/')) {
   router.replace('/catalog');
   return;
  }
  const url=new URL(window.location.href);
  url.searchParams.delete('city');
  if(path==='/catalog') url.searchParams.delete('page');
  if(url.search!==window.location.search) router.replace(path+url.search,{scroll:false});
 }
 const count=cart.reduce((s,i)=>s+i.quantity,0);
 return <div className="storefront"><a className="skip-link" href="#main">Перейти к содержимому</a><header className="header"><div className="topbar"><div className="container"><div className="city-switch" role="group" aria-label="Выберите город">
  {(Object.keys(cities) as City[]).map(key=><button key={key} type="button" disabled={busy}
   aria-pressed={city===key} onClick={()=>selectCity(key)}>
   {city===key&&<MapPin aria-hidden="true" size={15}/>}{cities[key]}
  </button>)}
 </div><nav>{infoLinks.map(([href,title])=><Link key={href} href={href}>{title}</Link>)}</nav><span>Выбирайте на сайте · оформляйте в WhatsApp</span></div></div>
 <div className="container header-row"><Link className="logo" href="/" aria-label="На главную"><img className="omega-logo" src={settings.logo||"/omega-logo.svg"} alt="OMEGA — техника для дома" width="200" height="54"/></Link><button className={'catalog-button '+(menu?'active':'')} onClick={()=>setMenu(!menu)} aria-expanded={menu} aria-controls="catalog-menu">{menu?<X size={21}/>:<Menu size={21}/>}<span>Каталог</span><ChevronDown size={17}/></button>
 <form className="search" role="search" onSubmit={e=>{e.preventDefault();setFocused(false);setMenu(false);router.push('/catalog?q='+encodeURIComponent(search.trim()));}}><Search size={20}/><input aria-label="Поиск товаров" placeholder="Я хочу найти…" value={search} onFocus={()=>{setFocused(true);setMenu(false);}} onBlur={()=>setTimeout(()=>setFocused(false),180)} onChange={e=>setSearch(e.target.value)}/>{search&&<button type="button" aria-label="Очистить поиск" onClick={()=>{setSearch('');setTerm('');}}><X size={17}/></button>}<button className="search-submit" aria-label="Найти"><ArrowUpRight size={20}/></button>
 {focused&&term.length>=2&&<div className="suggestions">{suggestions.isPending?<p>Ищем товары…</p>:suggestions.isError?<p>Поиск временно недоступен</p>:suggestions.data?.content.length?suggestions.data.content.slice(0,5).map(p=><Link key={p.id} href={'/products/'+p.slug} onClick={()=>setFocused(false)}>{p.name}<ChevronRight size={16}/></Link>):<p>По запросу ничего не найдено</p>}<button type="submit">Все результаты <ArrowUpRight size={16}/></button></div>}</form>
 <nav className="header-actions"><Link href="/favorites" className={path==='/favorites'?'active':''}><span><Heart/>{favorites.length>0&&<b>{favorites.length}</b>}</span><small>Избранное</small></Link><Link href="/cart" className={path==='/cart'?'active':''}><span><ShoppingBag/>{count>0&&<b>{count}</b>}</span><small>Корзина</small></Link><Link href="/account" className={path==='/account'?'active':''}><UserRound/><small>{account?.authenticated?'Профиль':'Войти'}</small></Link></nav></div>
 {menu&&<><button className="menu-backdrop" aria-label="Закрыть каталог" onClick={()=>setMenu(false)}/><div className="mega-menu container" id="catalog-menu"><div className="mega-title"><h2>Каталог техники</h2><Link href="/catalog" onClick={()=>setMenu(false)}>Все товары <ArrowUpRight size={18}/></Link></div><div className="menu-categories">{categories.data?.map(c=><Link key={c.id} href={'/catalog?category='+c.slug} onClick={()=>setMenu(false)}><CategoryIcon slug={c.slug}/>{c.name}<ChevronRight size={16}/></Link>)}</div><div className="menu-bottom"><Link href="/catalog?fresh=true" onClick={()=>setMenu(false)}>Новинки</Link><Link href="/catalog?sale=true" onClick={()=>setMenu(false)}>Товары со скидкой</Link><Link href="/catalog?hit=true" onClick={()=>setMenu(false)}>Хиты продаж</Link></div><nav className="menu-info">{infoLinks.map(([href,title])=><Link key={href} href={href} onClick={()=>setMenu(false)}>{title}</Link>)}</nav></div></>}
 </header><main id="main">{children}</main><footer className="footer"><div className="container footer-grid"><div><Link className="footer-brand" href="/"><img className="omega-logo" src={settings.logo||"/omega-logo.svg"} alt="OMEGA" width="200" height="54"/></Link><p>Бытовая техника для вашего дома.<br/>Выбор на сайте, детали заказа —<br/>в разговоре с менеджером.</p>{settings.instagram&&<a className="footer-instagram" href={settings.instagram} target="_blank" rel="noopener noreferrer"><Instagram size={18}/>Instagram</a>}{settings.map_url&&<a className="footer-map" href={settings.map_url} target="_blank" rel="noopener noreferrer"><MapPinned size={18}/>2GIS</a>}{settings.whatsapp&&<a className="footer-whatsapp" href={'https://wa.me/'+settings.whatsapp} target="_blank" rel="noreferrer"><MessageCircle size={18}/>WhatsApp</a>}</div><div><h3>Покупателям</h3><Link href="/catalog">Каталог товаров</Link><Link href="/catalog?fresh=true">Новинки</Link><Link href="/catalog?sale=true">Товары со скидкой</Link><Link href="/favorites">Избранное</Link></div><div><h3>Информация</h3><Link href="/info/about">О магазине</Link><Link href="/info/delivery">Доставка и самовывоз</Link><Link href="/info/warranty">Гарантия и возврат</Link><Link href="/info/contacts">Контакты</Link></div><div><h3>Как оформить заказ</h3><p>Добавьте товары в корзину и подготовьте заявку в WhatsApp. Наличие, доставку и оплату подтвердит менеджер.</p><Link href="/cart" className="footer-cart">Перейти в корзину <ArrowUpRight size={16}/></Link></div></div><div className="container footer-bottom"><span>© {new Date().getFullYear()} {settings.name}</span><Link href="/info/privacy">Обработка персональных данных</Link><span>Цены в кыргызских сомах</span></div></footer><button className="back-top" onClick={()=>window.scrollTo({top:0,behavior:'smooth'})} aria-label="Наверх"><ArrowUp size={22}/></button>
 <nav className="mobile-nav" aria-label="Основные разделы" onClick={()=>setMenu(false)}>
  <Link href="/" aria-current={path==='/'?'page':undefined}><House/>Главная</Link>
  <Link href="/catalog" aria-current={path==='/catalog'||path.startsWith('/products/')?'page':undefined}><Menu/>Каталог</Link>
  <Link href="/favorites" aria-current={path==='/favorites'?'page':undefined}><Heart/>Избранное{favorites.length>0&&<b>{favorites.length}</b>}</Link>
  <Link href="/cart" aria-current={path==='/cart'?'page':undefined}><ShoppingBag/>Корзина{count>0&&<b>{count}</b>}</Link>
  <Link href="/account" aria-current={path==='/account'?'page':undefined}><UserRound/>Профиль</Link>
 </nav></div>;
}
