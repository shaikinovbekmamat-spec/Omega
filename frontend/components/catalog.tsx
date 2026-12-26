'use client';
import Link from 'next/link';
import {useRouter,useSearchParams} from 'next/navigation';
import {useQuery} from '@tanstack/react-query';
import {useEffect,useRef,useState,type FormEvent} from 'react';
import {SlidersHorizontal,Grid2X2,List,ChevronRight,X,ArrowLeft,ArrowRight} from 'lucide-react';
import {useStore} from './providers';
import {api,Brand,Category,Page,Product,cities} from '@/lib/api';
import {Empty,Failure,ProductCard,Skeleton} from './ui';

function productCountLabel(count:number){
 const form=new Intl.PluralRules('ru').select(count);
 return form==='one'?'товар':form==='few'?'товара':'товаров';
}

export function Catalog(){
 const {city}=useStore();
 const params=useSearchParams();
 const router=useRouter();
 // Only apply changes from the mobile dialog on submit. Desktop filters update the URL immediately.
 const [draft,setDraft]=useState<URLSearchParams|null>(null);
 const dialog=useRef<HTMLDialogElement>(null);
 const filtersOpen=draft!==null;
 const filters=draft??params;
 useEffect(()=>{
  if(!filtersOpen) return;
  const panel=dialog.current!;
  panel.showModal();
  const desktop=window.matchMedia('(min-width: 851px)');
  const closeOnDesktop=()=>{if(desktop.matches) panel.close();};
  closeOnDesktop();
  desktop.addEventListener('change',closeOnDesktop);
  return ()=>desktop.removeEventListener('change',closeOnDesktop);
 },[filtersOpen]);
 const [view,setView]=useState('grid');const [brandSearch,setBrandSearch]=useState('');
 const categories=useQuery({queryKey:['categories'],queryFn:()=>api<Category[]>('/store/categories')});
 const brands=useQuery({queryKey:['brands'],queryFn:()=>api<Brand[]>('/store/brands')});
 const query=params.toString();const products=useQuery({queryKey:['catalog',city,query],queryFn:({signal})=>api<Page<Product>>('/store/products?'+query,{signal,city})});
 const category=categories.data?.find(c=>c.slug===params.get('category'));
 const title=params.get('q')?'Поиск: «'+params.get('q')+'»':category?.name||(params.has('sale')?'Товары со скидкой':params.has('fresh')?'Новинки':params.has('hit')?'Хиты продаж':'Каталог товаров');
 function navigate(next:URLSearchParams){
  router.push('/catalog'+(next.size?'?'+next.toString():''),{scroll:false});
 }
 function update(key:string,value:string){
  const next=new URLSearchParams(filters);
  if(value)next.set(key,value);else next.delete(key);
  if(key!=='page')next.delete('page');
  if(filtersOpen)setDraft(next);else navigate(next);
 }
 function apply(e:FormEvent<HTMLFormElement>){
  e.preventDefault();
  const form=new FormData(e.currentTarget);
  const next=new URLSearchParams(filters);
  for(const key of ['min','max']){
   const v=String(form.get(key)||'');
   if(v)next.set(key,v);else next.delete(key);
  }
  next.delete('page');
  dialog.current?.close();
  navigate(next);
 }
 const applied=[...params.entries()].filter(([k])=>!['page','sort','q','city'].includes(k));
 const groups=<>
 <div className="filter-group"><h3>Категории</h3><button className={!filters.has('category')?'current':''} aria-pressed={!filters.has('category')} onClick={()=>update('category','')}>Вся техника</button>{categories.data?.map(c=><button className={filters.get('category')===c.slug?'current':''} aria-pressed={filters.get('category')===c.slug} key={c.id} onClick={()=>update('category',c.slug)}>{c.name}</button>)}</div>
 <div className="filter-group"><h3>Цена, сом</h3><form id="catalog-price" key={filters.get('min')+':'+filters.get('max')} onSubmit={apply}><div className="price-inputs"><label><span>От</span><input name="min" type="number" min="0" step="0.01" inputMode="decimal" defaultValue={filters.get('min')||''}/></label><label><span>До</span><input name="max" type="number" min="0" step="0.01" inputMode="decimal" defaultValue={filters.get('max')||''}/></label></div>{!filtersOpen&&<button className="filter-apply">Применить цену</button>}</form></div>
 {!!brands.data?.length&&<div className="filter-group"><h3>Бренды</h3><input className="brand-search" placeholder="Найти бренд" aria-label="Поиск бренда" value={brandSearch} onChange={e=>setBrandSearch(e.target.value)}/>{brands.data.filter(b=>b.name.toLowerCase().includes(brandSearch.toLowerCase())).map(b=><label className="checkbox" key={b.id}><input type="checkbox" checked={(filters.get('brand')||'').split(',').includes(String(b.id))} onChange={e=>{const selected=(filters.get('brand')||'').split(',').filter(Boolean).filter(id=>id!==String(b.id));if(e.target.checked)selected.push(String(b.id));update('brand',selected.join(','));}}/>{b.name}</label>)}</div>}
 <div className="filter-group"><h3>Подборки</h3>{[['available','В наличии'],['fresh','Новинки'],['sale','Со скидкой'],['hit','Хиты продаж']].map(([key,label])=><label className="checkbox" key={key}><input type="checkbox" checked={filters.get(key)==='true'} onChange={e=>update(key,e.target.checked?'true':'')}/>{label}</label>)}</div>
 </>;
 return <div className="container catalog-page"><div className="breadcrumbs"><Link href="/">Главная</Link><ChevronRight size={14}/><span>{category?'Каталог / '+category.name:'Каталог'}</span></div><div className="page-heading"><h1>{title}</h1>{products.data&&<span>{products.data.totalElements} {productCountLabel(products.data.totalElements)}</span>}</div>
 <p className="catalog-lead">Выберите технику для дома — по категории, бренду и цене.</p>
 <div className="catalog-layout">
 {filtersOpen?<dialog className="filter-sheet" ref={dialog} aria-labelledby="filter-title"
  onClose={()=>{setDraft(null);setBrandSearch('');}}
  onClick={e=>{if(e.target===e.currentTarget)e.currentTarget.close();}}>
  <div className="filter-panel">
   <div className="filters-title"><h2 id="filter-title">Фильтры</h2><button className="icon-button" aria-label="Закрыть фильтры" onClick={()=>dialog.current?.close()}><X size={20}/></button></div>
   <div className="filter-scroll" tabIndex={0} role="region" aria-label="Параметры фильтра">{groups}</div>
   <div className="filter-actions">
    <button className="reset-filters" type="reset" form="catalog-price" onClick={()=>{
     const next=new URLSearchParams(params);
     for(const [key] of applied)next.delete(key);
     next.delete('page');
     setDraft(next);
     setBrandSearch('');
    }}>Сбросить</button>
    <button className="button primary" type="submit" form="catalog-price">Показать товары</button>
   </div>
  </div>
 </dialog>:<aside className="filters">{groups}<Link className="reset-filters" href="/catalog">Сбросить все фильтры</Link></aside>}
 <div className="catalog-results"><div className="catalog-toolbar"><button className="button secondary filter-toggle" aria-haspopup="dialog" aria-expanded={filtersOpen} onClick={()=>setDraft(new URLSearchParams(params))}><SlidersHorizontal size={18}/>Фильтры</button><label className="sort">Сортировать:<select value={params.get('sort')||'popular'} onChange={e=>update('sort',e.target.value)}><option value="popular">По популярности</option><option value="price-asc">Сначала дешевле</option><option value="price-desc">Сначала дороже</option><option value="new">Сначала новые</option></select></label><div className="view-controls"><button aria-label="Сетка" aria-pressed={view==='grid'} className={view==='grid'?'selected':''} onClick={()=>setView('grid')}><Grid2X2 size={20}/></button><button aria-label="Список" aria-pressed={view==='list'} className={view==='list'?'selected':''} onClick={()=>setView('list')}><List size={20}/></button></div></div>
 {!!applied.length&&<div className="filter-chips">{applied.map(([key,value])=><button key={key} onClick={()=>update(key,'')}>{({category:category?.name||value,brand:'Выбранные бренды',min:'От '+value,max:'До '+value,available:'В наличии',fresh:'Новинки',sale:'Со скидкой',hit:'Хиты'} as Record<string,string>)[key]||value}<X size={13}/></button>)}</div>}
 {products.isPending?<Skeleton/>:products.isError?<Failure error={products.error} retry={()=>products.refetch()}/>:products.data.content.length?<><div className={'product-grid '+(view==='list'?'list-view':'')}>{products.data.content.map(p=><ProductCard product={p} key={p.id}/>)}</div>{products.data.totalPages>1&&<nav className="pagination" aria-label="Страницы каталога"><button disabled={products.data.number===0} onClick={()=>update('page',String(products.data.number-1))}><ArrowLeft size={18}/></button><span>{products.data.number+1} из {products.data.totalPages}</span><button disabled={products.data.number+1>=products.data.totalPages} onClick={()=>update('page',String(products.data.number+1))}><ArrowRight size={18}/></button></nav>}</>:!applied.length&&!params.get('q')&&!params.has('page')?<Empty title={cities[city]+' — пока нет товаров'} action={false}>Выберите другой город вверху страницы.</Empty>:<Empty title="Пока ничего не нашлось" action={false}>Попробуйте другую категорию или сбросьте фильтры.<br/><Link href="/catalog" className="text-link">Показать весь каталог</Link></Empty>}
 </div></div></div>;
}
