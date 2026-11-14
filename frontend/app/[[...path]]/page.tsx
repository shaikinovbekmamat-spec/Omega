import {StorePage} from '@/components/store-page';
import {notFound} from 'next/navigation';
import type {Metadata} from 'next';
type Props={params:Promise<{path?:string[]}>};
const titles:Record<string,string>={catalog:'Каталог товаров',cart:'Корзина',favorites:'Избранное',account:'Личный кабинет',info:'Информация',requests:'Состав заявки',products:'Карточка товара'};
export async function generateMetadata({params}:Props):Promise<Metadata>{const {path=[]}=await params;return {title:titles[path[0]]||'Техника для вашего дома'};}
export default async function Page({params}:Props){const {path=[]}=await params;
 if(path.length>2 || path.length===1&&!['catalog','cart','favorites','account'].includes(path[0]) || path.length===2&&!['products','requests','info'].includes(path[0]))notFound();
 if(path[0]==='info'&&!['about','delivery','warranty','privacy','contacts','return'].includes(path[1]))notFound();
 return <StorePage/>;
}
