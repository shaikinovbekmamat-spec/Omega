'use client';
import Link from 'next/link';
import {useEffect,useRef,useState} from 'react';
import {ArrowRight,ChevronLeft,ChevronRight} from 'lucide-react';
import {useStoreContent} from './managed-content';
import {OmegaLogo3D} from './omega-logo-3d';

export function HomeHero(){
 const content=useStoreContent();
 const banners=content.data?.banners??[];
 const count=banners.length+1;
 const [slide,setSlide]=useState(0);
 const [hovered,setHovered]=useState(false);
 const [focused,setFocused]=useState(false);
 const [reducedMotion,setReducedMotion]=useState(false);
 const touch=useRef<{x:number;y:number}|null>(null);
 const swiped=useRef(false);
 const current=slide%count;
 const banner=current>0?banners[current-1]:undefined;
 useEffect(()=>{
  const preference=window.matchMedia('(prefers-reduced-motion: reduce)');
  const update=()=>setReducedMotion(preference.matches);
  update();preference.addEventListener('change',update);
  return()=>preference.removeEventListener('change',update);
 },[]);
 useEffect(()=>{
  if(hovered||focused||reducedMotion||count<2)return;
  const timer=setInterval(()=>setSlide(value=>(value+1)%count),7500);
  return()=>clearInterval(timer);
 },[hovered,focused,reducedMotion,count,current]);
 function change(index:number){setSlide((index+count)%count);}
 return <section className={'hero'+(banner?' hero-banner':'')} aria-label="Подборки магазина" aria-roledescription="карусель"
  onMouseEnter={()=>setHovered(true)} onMouseLeave={()=>setHovered(false)}
  onFocus={()=>setFocused(true)} onBlur={event=>{if(!event.currentTarget.contains(event.relatedTarget))setFocused(false);}}
  onTouchStart={event=>{const point=event.changedTouches[0];touch.current={x:point.clientX,y:point.clientY};swiped.current=false;}}
  onTouchEnd={event=>{if(!touch.current)return;const point=event.changedTouches[0];const dx=point.clientX-touch.current.x;const dy=point.clientY-touch.current.y;if(Math.abs(dx)>50&&Math.abs(dx)>Math.abs(dy)){swiped.current=true;change(current+(dx<0?1:-1));}touch.current=null;}}
  onTouchCancel={()=>{touch.current=null;}}
  onClickCapture={event=>{if(swiped.current){event.preventDefault();event.stopPropagation();swiped.current=false;}}}>
  {banner?<picture className="hero-banner-picture" key={banner.image_url}>
   {banner.mobile_image_url&&<source media="(max-width: 600px)" srcSet={banner.mobile_image_url}/>}
   <img className="hero-image" src={banner.image_url} alt=""/>
  </picture>:<div className="hero-art"><div className="hero-sculpture"><OmegaLogo3D/></div></div>}
  <div className="hero-shade"/>
  {banner?.link_url&&<Link className="hero-banner-link" href={banner.link_url} aria-label={banner.title} tabIndex={-1}/>}
  <div className="hero-content" key={current}>
   {!banner&&<span className="hero-tag"><span/>Для вашего дома</span>}
   <h1>{banner?banner.title:<>Техника, с которой<br/>дома лучше.</>}</h1>
   {banner?banner.description&&<p>{banner.description}</p>:<p>Для любимой кухни, свежего белья и маленьких повседневных радостей.</p>}
   <div className="hero-buttons">{(!banner||banner.link_url)&&<Link href={banner?.link_url||'/catalog'} className="button hero-cta">{banner?'Подробнее':'Выбрать технику'}<ArrowRight size={20}/></Link>}</div>
   {!banner&&<div className="hero-details"><span>Выбор на сайте</span><span>Заказ в WhatsApp</span><span>Цены в сомах</span></div>}
  </div>
  {count>1&&<div className="hero-controls">
   <div className="slide-dots">{Array.from({length:count},(_,index)=><button key={index} className={current===index?'selected':''} aria-label={index===0?'Слайд 1: OMEGA':`Слайд ${index+1}: ${banners[index-1].title}`} aria-current={current===index} onClick={()=>change(index)}/>)}</div>
   <span className="slide-number">{String(current+1).padStart(2,'0')}<i>/ {String(count).padStart(2,'0')}</i></span>
   <div><button aria-label="Предыдущий слайд" onClick={()=>change(current-1)}><ChevronLeft size={21}/></button><button aria-label="Следующий слайд" onClick={()=>change(current+1)}><ChevronRight size={21}/></button></div>
  </div>}
 </section>;
}
