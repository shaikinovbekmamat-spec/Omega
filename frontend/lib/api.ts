export const cities = {BISHKEK:'Бишкек', KARAKOL:'Каракол'} as const;
export type City = keyof typeof cities;
export function isCity(value:string|null):value is City {
 return value!==null && Object.hasOwn(cities,value);
}
export type Category = { id:number; name:string; slug:string; imageUrl?:string; parentId?:number };
export type Brand = { id:number; name:string; slug:string; logoUrl?:string };
export type Product = {
 colorName?:string|null; colorHex?:string|null; otherColors?:Product[];
 id:number; city:City; slug:string; sku:string; name:string; modelName?:string; description?:string;
 brand:Brand; category:Category; currentPrice:number|null; oldPrice:number|null; currency:string;
 stockStatus:string; stockQuantity:number|null; warrantyMonths?:number; isNew:boolean; isHit:boolean;
 published:boolean; discountPercentage:number|null; images:{imageUrl:string;altText:string}[];
 attributes:{key:string;name:string;value:string;unitOfMeasure?:string}[];
};
export type Page<T> = { content:T[]; totalElements:number; totalPages:number; number:number };
export type CartItem = { product:Product; quantity:number };
export type Account = { authenticated:boolean; profile?:{id:number;email:string;fullName:string;phoneNumber?:string;roles?:('CUSTOMER'|'MANAGER'|'ADMIN')[]} };
export type Settings = { name:string; whatsapp:string;logo?:string;phone?:string;address?:string;working_hours?:string;instagram?:string;map_url?:string };
export type CheckoutResult = {url:string;message:string;number:string;phone:string};
export class ApiError extends Error { constructor(public status:number, message:string, public code?:string){super(message);} }
export async function api<T>(path:string, {city,...init}:RequestInit & {city?:City} = {}):Promise<T> {
 if(city){
   const [route,query] = path.split('?');
   const params = new URLSearchParams(query);
   params.set('city',city);
   path = route+'?'+params;
 }
 const headers = new Headers(init.headers);
 if(init.method && !['GET','HEAD'].includes(init.method)) {
   const response = await fetch('/api/v1/auth/csrf', {credentials:'same-origin', cache:'no-store'});
   if(!response.ok) throw new ApiError(response.status, 'Не удалось получить защитный токен. Обновите страницу.');
   const csrf = await response.json(); headers.set(csrf.headerName,csrf.token);
 }
 if(init.body && typeof init.body === 'string' && !headers.has('Content-Type')) headers.set('Content-Type','application/json');
 const response = await fetch('/api/v1'+path, {...init, headers, credentials:'same-origin', cache:'no-store'});
 if(!response.ok) {
   const body = await response.json().catch(()=>({}));
   throw new ApiError(response.status, body.message || (response.status===401?'Войдите в аккаунт':'Не удалось выполнить запрос. Попробуйте ещё раз.'), body.code);
 }
 return response.status===204 || response.headers.get('content-length')==='0' ? undefined as T : response.json();
}
export const money = (n:number|null) => n===null ? 'Цена по запросу' : new Intl.NumberFormat('ru-KG',{maximumFractionDigits:2}).format(n)+' сом';
export const statusLabel = (p:Product) => p.stockQuantity===0 ? 'Нет в наличии' : ({IN_STOCK:'В наличии', ON_ORDER:'Под заказ', CHECK_AVAILABILITY:'Уточнить наличие', OUT_OF_STOCK:'Нет в наличии'}[p.stockStatus]||'Уточнить наличие');
export const canBuy = (p:Product) => p.published && p.stockStatus!=='OUT_OF_STOCK' && p.stockQuantity!==0;
