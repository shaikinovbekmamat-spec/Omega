import type {Metadata} from 'next';
import {Suspense} from 'react';
import {Providers} from '@/components/providers';
import {Shell} from '@/components/shell';
import './globals.css';
export const metadata:Metadata={title:{default:'OMEGA — бытовая техника',template:'%s · Магазин бытовой техники'},description:'Каталог бытовой техники. Выбор товаров и оформление заявки через WhatsApp.',robots:{index:false,follow:false}};
export default function RootLayout({children}:{children:React.ReactNode}) {return <html lang="ru"><body><Providers><Suspense fallback={<main className="container">Загрузка магазина…</main>}><Shell>{children}</Shell></Suspense></Providers></body></html>;}
