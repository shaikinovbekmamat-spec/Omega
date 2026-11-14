import Link from 'next/link';
export default function NotFound(){return <div className="container information-page"><span className="eyebrow">404</span><h1>Страница не найдена</h1><p className="info-lead">Возможно, ссылка изменилась. Продолжите выбор техники в каталоге.</p><Link href="/catalog" className="button primary">Перейти в каталог</Link></div>;}
