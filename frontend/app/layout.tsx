import type {Metadata,Viewport} from 'next';
import {Suspense} from 'react';
import {Providers} from '@/components/providers';
import {Shell} from '@/components/shell';
import './globals.css';
import './storefront.css';
export const viewport:Viewport={
 width:'device-width',initialScale:1,viewportFit:'cover',interactiveWidget:'resizes-content',
 themeColor:'#f4efe6',
};
export const metadata:Metadata={title:{default:'OMEGA — бытовая техника',template:'%s · Магазин бытовой техники'},description:'Каталог бытовой техники. Выбор товаров и оформление заявки через WhatsApp.',robots:{index:false,follow:false}};
export default function RootLayout({children}:{children:React.ReactNode}) {
 return <html lang="ru"><head><link rel="preconnect" href="https://fonts.googleapis.com"/><link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="anonymous"/><link href="https://fonts.googleapis.com/css2?family=Fraunces:ital,opsz,wght@0,9..144,500;0,9..144,600;0,9..144,700;1,9..144,500&family=Manrope:wght@400;500;600;700;800&display=swap" rel="stylesheet"/></head>
  <body>
   {/* Hydrate the header and its provider together before restoring the saved city. */}
   <Suspense fallback={<main className="container">Загрузка магазина…</main>}>
    <Providers><Shell>{children}</Shell></Providers>
   </Suspense>
  </body>
 </html>;
}
