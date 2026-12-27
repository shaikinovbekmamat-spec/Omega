'use client';
import Link from 'next/link';
import {useQuery,useQueryClient} from '@tanstack/react-query';
import {useState} from 'react';
import {Heart,ShoppingBag,MessageCircle,ChevronRight,Minus,Plus,Truck,ShieldCheck} from 'lucide-react';
import {api,ApiError,Product,canBuy,money,statusLabel} from '@/lib/api';
import {Failure,Empty,Skeleton,ProductImage,ColorOptions} from './ui';
import {useStore} from './providers';
import {Checkout} from './checkout';
import {PhotoViewer} from './photo-viewer';
export function ProductPage({slug}:{slug:string}) {
 const store=useStore();
 const data=useQuery({queryKey:['product',store.city,slug],queryFn:()=>api<Product>('/products/'+encodeURIComponent(slug),{city:store.city}),retry:false});

 if(data.isPending)return <div className="container section"><Skeleton/></div>;
 if(data.error instanceof ApiError && data.error.status===404)return <div className="container section"><Empty title="Товар недоступен в этом городе">Выберите другой город вверху страницы или посмотрите каталог.</Empty></div>;
 if(data.isError)return <div className="container section"><Failure error={data.error} retry={()=>data.refetch()}/></div>;
 return <ProductDetails p={data.data} key={data.data.id}/>;
}

function ProductDetails({p}:{p:Product}){
 const store=useStore();
 const client=useQueryClient();
 const [quantity,setQuantity]=useState(1);
 const [image,setImage]=useState(0);
 const [tab,setTab]=useState('description');
 const [checkout,setCheckout]=useState(false);
 const [zoom,setZoom]=useState(false);
 function selectColor(next:Product){
  const {otherColors=[],...current}=p;
  const options=[current,...otherColors].filter(color=>color.id!==next.id);
  client.setQueryData(['product',store.city,next.slug],{...next,otherColors:options});
  const url=new URL(window.location.href);
  url.pathname='/products/'+encodeURIComponent(next.slug);
  window.history.replaceState(null,'',url);
 }
 const favorite=store.favorites.some(i=>i.id===p.id);const max=Math.min(99,p.stockQuantity??99);
 return <div className="product-page"><div className="container"><div className="breadcrumbs"><Link href="/">Главная</Link><ChevronRight size={14}/><Link href={'/catalog?category='+p.category.slug}>{p.category.name}</Link><ChevronRight size={14}/><span>{p.name}</span></div><div className="product-detail"><div className="gallery"><button className="main-photo" onClick={()=>p.images.length&&setZoom(true)} aria-label="Увеличить фотографию">{p.images[image]?<img key={p.images[image].imageUrl} src={p.images[image].imageUrl} alt={p.images[image].altText||p.name}/>:<ProductImage product={p}/>}</button>{p.images.length>1&&<div className="thumbnails">{p.images.map((i,n)=><button key={i.imageUrl} className={n===image?'selected':''} onClick={()=>setImage(n)} aria-label={'Фото '+(n+1)}><img src={i.imageUrl} alt={i.altText}/></button>)}</div>}
 <ColorOptions product={p} selected={p} onSelect={selectColor}/>
 </div><div className="product-info"><div className="product-meta"><span>{p.brand.name}</span><span>Артикул: {p.sku}</span></div><h1>{p.name}</h1><span className={'stock '+(!canBuy(p)?'unavailable':'')}>{statusLabel(p)}</span><div className="detail-price">{p.oldPrice&&p.currentPrice!==null&&p.oldPrice>p.currentPrice&&<del>{money(p.oldPrice)}</del>}<strong>{money(p.currentPrice)}</strong>{p.discountPercentage!==null&&<span className="badge discount">−{p.discountPercentage}%</span>}</div>
 <div className="purchase-row"><div className="quantity"><button disabled={quantity<=1} onClick={()=>setQuantity(q=>q-1)} aria-label="Уменьшить количество"><Minus size={17}/></button><span>{quantity}</span><button disabled={quantity>=max} onClick={()=>setQuantity(q=>q+1)} aria-label="Увеличить количество"><Plus size={17}/></button></div><button className="button primary" disabled={!canBuy(p)||store.busy} onClick={()=>store.add(p,quantity).catch(()=>{})}><ShoppingBag size={20}/>В корзину</button><button className={'icon-button '+(favorite?'selected':'')} aria-label="В избранное" aria-pressed={favorite} onClick={()=>store.toggleFavorite(p)}><Heart fill={favorite?'currentColor':'none'}/></button></div><button className="button whatsapp full-width" disabled={!canBuy(p)} onClick={()=>setCheckout(true)}><MessageCircle size={21}/>Заказать в WhatsApp</button><p className="purchase-note">Наличие, доставку и оплату подтвердит менеджер.</p><div className="product-service"><Link href="/info/delivery"><Truck size={23}/><div><strong>Доставка и самовывоз</strong><span>Условия уточняются при заказе</span></div><ChevronRight size={18}/></Link><Link href="/info/warranty"><ShieldCheck size={23}/><div><strong>Гарантия на технику</strong><span>{p.warrantyMonths?p.warrantyMonths+' мес. — уточните условия':'Уточните условия для этой модели'}</span></div><ChevronRight size={18}/></Link></div>
 {!!p.attributes.length&&<div className="key-specs">{p.attributes.slice(0,4).map(a=><div key={a.key}><span>{a.name}</span><strong>{a.value} {a.unitOfMeasure}</strong></div>)}</div>}</div></div>
 <div className="product-tabs" role="tablist">{[['description','Описание'],['specs','Характеристики'],['reviews','Отзывы']].map(([id,label])=><button role="tab" aria-selected={tab===id} className={tab===id?'selected':''} key={id} onClick={()=>setTab(id)}>{label}</button>)}</div><section className="tab-content" role="tabpanel">{tab==='description'?<><h2>О товаре</h2><p className="description">{p.description||'Подробное описание этой модели пока не добавлено.'}</p></>:tab==='specs'?<><h2>Характеристики</h2>{p.attributes.length?<dl className="specs">{p.attributes.map(a=><div key={a.key}><dt>{a.name}</dt><dd>{a.value} {a.unitOfMeasure}</dd></div>)}</dl>:<p>Характеристики пока не добавлены.</p>}</>:<Empty title="Пока нет отзывов" action={false}>Отзывы для этого товара ещё не опубликованы.</Empty>}</section></div>
 {checkout&&<Checkout items={[{product:p,quantity}]} onClose={()=>setCheckout(false)}/>} {zoom&&p.images[image]&&<PhotoViewer product={p} index={image} onChange={setImage} onClose={()=>setZoom(false)}/>}</div>;
}
