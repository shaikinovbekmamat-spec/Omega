'use client';
import Link from 'next/link';
import {useState} from 'react';
import {ArrowUpRight} from 'lucide-react';
import {Category} from '@/lib/api';
import {CategoryIcon} from './shell';

const covers:Record<string,{file:string;scene:boolean}>={
 'holodilniki':{file:'holodilniki',scene:false},
 'stiralnye-mashiny':{file:'stiralnye-mashiny',scene:false},
 'televizory':{file:'televizory',scene:false},
 'sushilnye-mashiny':{file:'sushilnye-mashiny',scene:true},
 'kuhonnaya-tehnika':{file:'kuhonnaya-tehnika',scene:true},
 'morozilnye-kamery':{file:'morozilnye-kamery',scene:true},
 'pylesosy':{file:'pylesosy',scene:true},
 'melkaya-bytovaya-tehnika':{file:'melkaya-bytovaya-tehnika',scene:true},
};

export function CategoryTile({category,index}:{category:Category;index:number}){
 const [failed,setFailed]=useState<string[]>([]);
 const cover=covers[category.slug];
 const custom=category.imageUrl&&!failed.includes(category.imageUrl)?category.imageUrl:undefined;
 const fallback=cover?`/categories/${cover.file}.webp`:undefined;
 const image=custom||(fallback&&!failed.includes(fallback)?fallback:undefined);
 const scene=!!custom||cover?.scene;
 return <Link className={'category-tile'+(image?(scene?' category-scene':' category-product-photo'):'')} href={'/catalog?category='+encodeURIComponent(category.slug)}>
  <span className="category-index">{String(index+1).padStart(2,'0')}</span>
  <div className="category-visual">{image?<img src={image} alt="" loading="lazy" decoding="async" width={1000} height={1000} onError={()=>setFailed(previous=>[...previous,image])}/>:<CategoryIcon slug={category.slug} size={90}/>}</div>
  <div className="category-caption"><h3>{category.name}</h3><ArrowUpRight size={21}/></div>
 </Link>;
}
