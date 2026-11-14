'use client';
import {useQuery} from '@tanstack/react-query';
import {api} from '@/lib/api';
type Content={banners:{title:string;description?:string;image_url:string;mobile_image_url?:string;link_url?:string}[];benefits:{title:string;description?:string}[]};
export function useStoreContent(){return useQuery({queryKey:['store-content'],queryFn:()=>api<Content>('/store/content')});}
export function ManagedContent({part}:{part:'benefits'}){
 const data=useStoreContent();
 return data.data?.benefits.length?<section className="managed-benefits" aria-label="Преимущества магазина">{data.data.benefits.map((b,i)=><article key={i}><h3>{b.title}</h3><p>{b.description}</p></article>)}</section>:null;
}
