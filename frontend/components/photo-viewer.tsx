'use client';

import {useLayoutEffect,useRef} from 'react';
import {ChevronLeft,ChevronRight,X} from 'lucide-react';
import type {Product} from '@/lib/api';

type Props={
 product:Product;
 index:number;
 onChange:(index:number)=>void;
 onClose:()=>void;
};

export function PhotoViewer({product,index,onChange,onClose}:Props){
 const dialog=useRef<HTMLDialogElement>(null);
 const track=useRef<HTMLDivElement>(null);
 const initial=useRef(index);
 const images=product.images;

 useLayoutEffect(()=>{
  const modal=dialog.current!;
  const strip=track.current!;
  modal.showModal();
  strip.scrollLeft=initial.current*strip.clientWidth;
  return ()=>modal.close();
 },[]);

 function goTo(n:number){
  const strip=track.current!;
  const target=(n+images.length)%images.length;
  strip.scrollTo({left:target*strip.clientWidth,behavior:'instant'});
  onChange(target);
 }

 return <dialog ref={dialog} className="photo-viewer" aria-label={'Фотографии — '+product.name}
  onCancel={onClose}
  onClick={event=>{if(event.target===event.currentTarget)onClose();}}
  onKeyDown={event=>{
   if(event.key==='ArrowLeft'||event.key==='ArrowRight'){
    event.preventDefault();
    goTo(index+(event.key==='ArrowRight'?1:-1));
   }
  }}>
  <button type="button" className="photo-close" aria-label="Закрыть фотографию" onClick={onClose}><X/></button>
  <div className="photo-track" ref={track} onScroll={event=>{
   const strip=event.currentTarget;
   if(!strip.clientWidth)return;
   const n=Math.round(strip.scrollLeft/strip.clientWidth);
   if(n!==index&&n>=0&&n<images.length)onChange(n);
  }}>
   {images.map((img,n)=><div className="photo-slide" key={img.imageUrl+n} aria-hidden={index!==n}
    onClick={event=>{if(event.target===event.currentTarget)onClose();}}>
    <img src={img.imageUrl} alt={img.altText||product.name} draggable={false}
     loading={n===initial.current?'eager':'lazy'}/>
   </div>)}
  </div>
  {images.length>1&&<div className="photo-controls">
   <button type="button" aria-label="Предыдущее фото" onClick={()=>goTo(index-1)}><ChevronLeft/></button>
   <span role="status" aria-atomic="true">{index+1} из {images.length}</span>
   <button type="button" aria-label="Следующее фото" onClick={()=>goTo(index+1)}><ChevronRight/></button>
  </div>}
 </dialog>;
}
