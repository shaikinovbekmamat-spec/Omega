'use client';
import {createContext,useContext,useEffect,useState,ReactNode} from 'react';
import {QueryClient,QueryClientProvider,useQuery,useQueryClient} from '@tanstack/react-query';
import {api,Account,CartItem,Product,Settings,City,isCity} from '@/lib/api';

type Store = { city:City; changeCity:(city:City)=>void; cart:CartItem[]; account:Account|undefined; settings:Settings; favorites:Product[]; busy:boolean;
 add:(p:Product,q?:number)=>Promise<void>; quantity:(id:number,q:number)=>Promise<void>; remove:(id:number)=>Promise<void>;
 toggleFavorite:(p:Product)=>Promise<void>; refresh:()=>Promise<void>; notify:(s:string)=>void };
const Context = createContext<Store|null>(null);
export function useStore(){ const value=useContext(Context); if(!value)throw new Error('Store provider missing');return value; }
function StoreProvider({children}:{children:ReactNode}) {
 const client=useQueryClient(); const [toast,setToast]=useState(''); const [busy,setBusy]=useState(false);
 const [city,setCity]=useState<City>('BISHKEK');
 function changeCity(next:City) {
  setCity(next);
  setToast('');
  try { localStorage.setItem('omega-city',next); } catch {}
 }
 useEffect(()=>{
  const linkedCity=new URLSearchParams(window.location.search).get('city');
  if(isCity(linkedCity)) { changeCity(linkedCity); return; }
  try {
   const savedCity=localStorage.getItem('omega-city');
   if(isCity(savedCity)) setCity(savedCity);
  } catch {}
 },[]);
 const [localFavorites,setLocalFavorites]=useState<Product[]>([]);
 const account=useQuery({queryKey:['account'],queryFn:()=>api<Account>('/auth/me')});
 const cart=useQuery({queryKey:['cart',city],queryFn:()=>api<CartItem[]>('/cart',{city})});
 const settings=useQuery({queryKey:['settings'],queryFn:()=>api<Settings>('/store/settings'),refetchOnWindowFocus:true});
 const saved=useQuery({queryKey:['favorites',city,account.data?.profile?.id],queryFn:()=>api<Product[]>('/wishlist',{city}),enabled:!!account.data?.authenticated});
 const guestSaved=useQuery({queryKey:['guest-favorites',city,localFavorites.map(p=>p.id)],queryFn:()=>api<Product[]>('/store/selection?ids='+localFavorites.slice(0,100).map(p=>p.id).join(','),{city}),enabled:!account.data?.authenticated&&localFavorites.length>0});
 useEffect(()=>{try{const raw=JSON.parse(localStorage.getItem('omega-favorites')||'[]');if(Array.isArray(raw))setLocalFavorites(raw);}catch{}},[]);
 useEffect(()=>{if(!toast)return;const timer=setTimeout(()=>setToast(''),4500);return()=>clearTimeout(timer);},[toast]);
 async function refresh(){await Promise.all([client.invalidateQueries({queryKey:['account']}),client.invalidateQueries({queryKey:['cart']}),client.invalidateQueries({queryKey:['favorites']})]);}
 useEffect(()=>{
  if(!account.data?.authenticated || !localFavorites.length)return;
  let active=true;
  (async()=>{try{for(const p of localFavorites)await api('/wishlist/'+p.id,{city:p.city??'BISHKEK',method:'POST'});
   if(active){setLocalFavorites([]);localStorage.removeItem('omega-favorites');await client.invalidateQueries({queryKey:['favorites']});}
  }catch{if(active)setToast('Не удалось объединить избранное. Сохранённые товары остались в этом браузере.');}})();
  return()=>{active=false;};
 },[account.data?.authenticated,localFavorites,client]);
 async function mutate(path:string,method:string,body?:unknown){setBusy(true);try{const updated=await api<CartItem[]>(path,{city,method,body:body?JSON.stringify(body):undefined});client.setQueryData(['cart',city],updated);}catch(e){setToast((e as Error).message);throw e;}finally{setBusy(false);}}
 async function toggleFavorite(p:Product){
  try{if(account.data?.authenticated){await api('/wishlist/'+p.id,{city,method:saved.data?.some(x=>x.id===p.id)?'DELETE':'POST'});await client.invalidateQueries({queryKey:['favorites']});}
  else {if(localFavorites.length>=100&&!localFavorites.some(x=>x.id===p.id)){setToast('В избранном можно сохранить до 100 товаров.');return;}const next=localFavorites.some(x=>x.id===p.id)?localFavorites.filter(x=>x.id!==p.id):[...localFavorites,p];setLocalFavorites(next);localStorage.setItem('omega-favorites',JSON.stringify(next));}}
  catch(e){setToast((e as Error).message);}
 }
 return <Context.Provider value={{city,changeCity,cart:cart.data||[],account:account.data,settings:settings.data||{name:'Название магазина',whatsapp:''},favorites:account.data?.authenticated?saved.data||[]:localFavorites.length?(guestSaved.data||[]):[],busy,
 add:async(p,q=1)=>{await mutate('/cart/items','POST',{productId:p.id,quantity:q});setToast('Товар добавлен в корзину');},
 quantity:(id,q)=>mutate('/cart/items/'+id,'PUT',{quantity:q}),remove:id=>mutate('/cart/items/'+id,'DELETE'),toggleFavorite,refresh,notify:setToast}}>
 {children}{toast&&<div className="toast" role="status">{toast}<button onClick={()=>setToast('')} aria-label="Закрыть уведомление">×</button></div>}
 </Context.Provider>;
}
export function Providers({children}:{children:ReactNode}) {const [client]=useState(()=>new QueryClient({defaultOptions:{queries:{retry:1,staleTime:15000,refetchOnWindowFocus:false}}}));return <QueryClientProvider client={client}><StoreProvider>{children}</StoreProvider></QueryClientProvider>;}
