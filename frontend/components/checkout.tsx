'use client';
import {useEffect,useRef,useState} from 'react';
import {useQueryClient} from '@tanstack/react-query';
import {X,MessageCircle,Copy,Check} from 'lucide-react';
import {api,CartItem,CheckoutResult} from '@/lib/api';
import {useStore} from './providers';
export function Checkout({items,onClose}:{items:CartItem[];onClose:()=>void}) {
 const {settings,notify,refresh,city}=useStore();const client=useQueryClient();const dialog=useRef<HTMLDialogElement>(null);
 const key=useRef(crypto.randomUUID());const [result,setResult]=useState<CheckoutResult|null>(null);const [busy,setBusy]=useState(false);const [error,setError]=useState('');const [copied,setCopied]=useState(false);
 useEffect(()=>{dialog.current?.showModal();},[]);
 async function prepare(){setBusy(true);setError('');try{setResult(await api<CheckoutResult>('/requests',{city,method:'POST',body:JSON.stringify({key:key.current,items:items.map(i=>({productId:i.product.id,quantity:i.quantity,expectedPrice:i.product.currentPrice}))})}));}catch(e){setError((e as Error).message);await refresh();await client.invalidateQueries({queryKey:['product']});key.current=crypto.randomUUID();}finally{setBusy(false);}}
 return <dialog ref={dialog} className="checkout-dialog" onCancel={onClose}><button className="dialog-close" onClick={onClose} aria-label="Закрыть"><X/></button><span className="whatsapp-symbol"><MessageCircle size={30}/></span><h2>{result?'Заявка подготовлена':'Продолжим в WhatsApp'}</h2><p>Откроется WhatsApp с составом заказа. Отправьте сообщение менеджеру для подтверждения наличия, доставки и оплаты.</p>{error&&<p className="form-error" role="alert">{error}</p>}{!settings.whatsapp?<p className="notice">Номер WhatsApp магазина ещё не указан. Оформление станет доступно после его настройки.</p>:result?<><div className="request-number">Заявка {result.number}</div><textarea readOnly aria-label="Текст сообщения" value={result.message}/><a className="button whatsapp" href={result.url} target="_blank" rel="noreferrer"><MessageCircle size={19}/>Открыть WhatsApp</a><button className="button secondary" onClick={async()=>{try{await navigator.clipboard.writeText(result.message);setCopied(true);}catch{notify('Выделите и скопируйте текст сообщения вручную.');}}}>{copied?<Check size={18}/>:<Copy size={18}/>} {copied?'Скопировано':'Скопировать сообщение'}</button><small>Номер магазина: +{result.phone}. Корзина сохранена.</small></>:<button className="button whatsapp" disabled={busy} onClick={prepare}>{busy?'Проверяем цены…':'Подготовить сообщение'}<MessageCircle size={19}/></button>}</dialog>;
}
