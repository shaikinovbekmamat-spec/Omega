'use client';
import {useState} from 'react';
import {useQuery} from '@tanstack/react-query';
import {CheckCircle2} from 'lucide-react';
import {api,money,Page,City,cities} from '@/lib/api';
import {Empty,Failure} from './ui';
import styles from './purchase-history.module.css';

type Purchase = {number:string;city:City|null;createdAt:string;total:number;items:{name:string;sku:string;quantity:number;price:number|null;subtotal:number}[]};
export function PurchaseHistory({userId}:{userId:number}) {
 const [page,setPage]=useState(0);
 const history=useQuery({queryKey:['purchase-history',userId,page],queryFn:()=>api<Page<Purchase>>('/requests/history?page='+page),staleTime:0});
 return <section id="purchase-history" className={styles.history} aria-labelledby="purchase-history-title">
  <h2 id="purchase-history-title">История покупок</h2>
  <p className={styles.description}>Здесь отображаются только успешно завершённые покупки, оформленные в вашем аккаунте.</p>
  {history.isPending?<p role="status">Загружаем покупки…</p>:history.isError?<Failure error={history.error} retry={()=>history.refetch()}/>:<>
   {history.data.content.length===0?<Empty title={page===0?'Завершённых покупок пока нет':'На этой странице покупок нет'}>Покупка появится здесь, когда менеджер отметит заказ как завершённый.</Empty>:history.data.content.map(order=><article key={order.number} className={styles.order}>
    <header className={styles.header}><div><h3>Заказ № {order.number}</h3><p>Оформлен <time dateTime={order.createdAt}>{new Date(order.createdAt).toLocaleDateString('ru-RU',{day:'numeric',month:'long',year:'numeric',timeZone:'Asia/Bishkek'})}</time>{order.city&&' · '+cities[order.city]}</p></div><span className={styles.status}><CheckCircle2 size={17}/>Завершён</span></header>
    <ul className={styles.items}>{order.items.map((item,index)=><li key={index}><div><strong>{item.name}</strong><small>Артикул: {item.sku}</small><small>{item.quantity} шт. · {money(item.price)}</small></div><strong>{money(item.price===null?null:item.subtotal)}</strong></li>)}</ul>
    <footer className={styles.total}><span>{order.items.some(item=>item.price===null)?'Сумма позиций с известной ценой':'Итого'}</span><strong>{money(order.total)}</strong></footer>
   </article>)}
   {(history.data.totalPages>1||page>0)&&<nav className={styles.pagination} aria-label="Страницы истории покупок"><button className="button secondary" disabled={page===0} onClick={()=>setPage(page-1)}>Назад</button><span>Страница {page+1}</span><button className="button secondary" disabled={page+1>=history.data.totalPages} onClick={()=>setPage(page+1)}>Далее</button></nav>}
  </>}
 </section>;
}
