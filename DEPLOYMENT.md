# 🚀 Инструкция по деплою Omega на Railway + Vercel

## 📋 Обзор

- **Backend (Spring Boot) + PostgreSQL** → Railway
- **Frontend (Next.js)** → Vercel

## Часть 1️⃣: Деплой Backend на Railway

### Шаг 1: Создание проекта на Railway

1. Зайди на [railway.app](https://railway.app)
2. Нажми **"Start a New Project"**
3. Выбери **"Deploy from GitHub repo"**
4. Авторизуй Railway доступ к твоему GitHub
5. Выбери репозиторий **shaikinovbekmamat-spec/Omega**

### Шаг 2: Добавление PostgreSQL

1. В проекте нажми **"+ New"** → **"Database"** → **"Add PostgreSQL"**
2. Railway автоматически создаст базу данных
3. Запомни название сервиса (обычно `postgres`)

### Шаг 3: Настройка переменных окружения Backend

В настройках твоего backend-сервиса добавь переменные:

**Обязательные:**

```bash
# Database (Railway автоматически предоставит переменные для postgres)
DATABASE_URL=${{Postgres.DATABASE_URL}}

# Или вручную (если DATABASE_URL не работает):
DB_HOST=${{Postgres.PGHOST}}
DB_PORT=${{Postgres.PGPORT}}
DB_NAME=${{Postgres.PGDATABASE}}
DB_USERNAME=${{Postgres.PGUSER}}
DB_PASSWORD=${{Postgres.PGPASSWORD}}

# Security
JWT_SECRET=твой-секретный-jwt-ключ-минимум-32-символа

# CORS - ВАЖНО! Добавь URL твоего Vercel сайта после деплоя
CORS_ORIGINS=https://your-site.vercel.app

# Store настройки
STORE_NAME=Omega
STORE_URL=https://your-site.vercel.app

# Docker
DOCKER_COMPOSE_ENABLED=false
```

**Опциональные (для email подтверждения):**

```bash
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=omega.online.kg@gmail.com
MAIL_PASSWORD=твой-app-password-от-gmail
MAIL_HEALTH_ENABLED=true
```

**Опциональные (для WhatsApp):**

```bash
WHATSAPP_NUMBER=996XXXXXXXXX
```

**Опциональные (для хранения медиа - AWS S3 или совместимое):**

```bash
STORAGE_TYPE=s3
S3_BUCKET=omega-media
S3_REGION=us-east-1
S3_ACCESS_KEY=твой-ключ
S3_SECRET_KEY=твой-секрет
# Для Cloudflare R2:
S3_ENDPOINT=https://ACCOUNT_ID.r2.cloudflarestorage.com
```

### Шаг 4: Настройка деплоя

1. В разделе **"Settings"** → **"Deploy"**
2. Убедись что:
   - **Root Directory**: `/` (пусто)
   - **Build Command**: автоопределение
   - **Start Command**: автоопределение (использует Dockerfile)
3. Сохрани

### Шаг 5: Деплой!

1. Railway автоматически начнет деплой
2. Подожди 5-10 минут (первая сборка)
3. После деплоя получишь URL типа: `https://omega-production-xxxx.up.railway.app`
4. Проверь здоровье: `https://твой-url.up.railway.app/actuator/health`

**✅ Backend готов!** Скопируй URL - он понадобится для фронтенда.

---

## Часть 2️⃣: Деплой Frontend на Vercel

### Шаг 1: Подготовка

1. Открой файл `frontend/.env.production`
2. Замени URL на реальный Railway URL:

```env
BACKEND_URL=https://твой-railway-backend.up.railway.app
NEXT_TELEMETRY_DISABLED=1
```

3. Закоммить и запушить изменения в GitHub

### Шаг 2: Создание проекта на Vercel

1. Зайди на [vercel.com](https://vercel.com)
2. Нажми **"Add New..."** → **"Project"**
3. Import твой репозиторий **shaikinovbekmamat-spec/Omega**
4. Vercel автоматически определит Next.js

### Шаг 3: Настройка проекта

**Framework Preset:** Next.js

**Root Directory:** `frontend`

**Build Command:** `pnpm install --frozen-lockfile && pnpm build`

**Output Directory:** `.next` (автоматически)

**Install Command:** `pnpm install --frozen-lockfile`

### Шаг 4: Environment Variables

Добавь переменную окружения:

```
BACKEND_URL = https://твой-railway-backend.up.railway.app
```

### Шаг 5: Deploy!

1. Нажми **"Deploy"**
2. Подожди 2-3 минуты
3. Получишь URL: `https://omega.vercel.app` (или что-то похожее)

**✅ Frontend готов!**

---

## Часть 3️⃣: Финальная настройка

### Обновление CORS на Backend

1. Вернись в Railway → Backend Service → Variables
2. Обнови `CORS_ORIGINS`:

```bash
CORS_ORIGINS=https://твой-vercel-сайт.vercel.app,https://твой-другой-домен.com
```

3. Обнови `STORE_URL`:

```bash
STORE_URL=https://твой-vercel-сайт.vercel.app
```

4. Railway автоматически перезапустит backend

### Тестирование

1. Открой твой Vercel сайт
2. Проверь:
   - ✅ Главная страница загружается
   - ✅ Категории отображаются
   - ✅ Поиск работает
   - ✅ Можно добавить товар в корзину
   - ✅ Регистрация работает (если настроил SMTP)

---

## 🔧 Полезные команды

### Логи Railway:
```bash
# Установи Railway CLI (опционально)
npm i -g @railway/cli
railway login
railway logs
```

### Логи Vercel:
Смотри в dashboard: Deployments → твой деплой → Function Logs

### Пересборка:
- **Railway**: Push в GitHub → автодеплой
- **Vercel**: Push в GitHub → автодеплой

---

## 🌐 Подключение собственного домена

### На Vercel:
1. Settings → Domains → Add Domain
2. Следуй инструкциям для DNS

### На Railway:
1. Settings → Domains → Custom Domain
2. Добавь CNAME запись в DNS

---

## 💰 Мониторинг расходов Railway

1. Dashboard → Usage
2. Следи чтобы не превысить $5/месяц
3. Если приближается к лимиту - добавь платежную карту

**Примерное потребление:**
- Backend: ~$2-3/месяц
- PostgreSQL: ~$1/месяц
- **Итого:** ~$3-4/месяц ✅ (в пределах бесплатных $5)

---

## ❗ Важные замечания

1. **Первый запуск медленный** - Railway собирает Java приложение ~5-10 мин
2. **База данных**: Делай бэкапы! Railway может удалить данные при удалении сервиса
3. **Секреты**: Никогда не коммить `.env` файлы с паролями
4. **CORS**: Обязательно добавь Vercel URL в `CORS_ORIGINS`, иначе API не будет работать
5. **HTTPS**: Всегда используй HTTPS URLs (Railway и Vercel предоставляют бесплатно)

---

## 🐛 Troubleshooting

### Backend не запускается:
- Проверь переменные базы данных
- Посмотри логи: Railway dashboard → твой сервис → Deployments → View Logs

### Frontend не видит API:
- Проверь `BACKEND_URL` в Vercel
- Проверь `CORS_ORIGINS` на Railway
- Открой DevTools → Network → проверь запросы к `/api/*`

### База данных не подключается:
- Убедись что PostgreSQL сервис запущен
- Проверь что переменные `${{Postgres.*}}` корректно подставлены

### 502 Bad Gateway:
- Подожди ~1 минуту (Railway может быть в процессе перезапуска)
- Проверь health endpoint: `/actuator/health`

---

## 📞 Дополнительная настройка

### Cloudflare R2 для медиа (бесплатно 10GB):

1. Зарегистрируйся на [cloudflare.com](https://cloudflare.com)
2. R2 → Create bucket → `omega-media`
3. Получи Access Key и Secret Key
4. Добавь в Railway:

```bash
STORAGE_TYPE=s3
S3_BUCKET=omega-media
S3_REGION=auto
S3_ENDPOINT=https://ТВОЙ_ACCOUNT_ID.r2.cloudflarestorage.com
S3_ACCESS_KEY=твой-ключ
S3_SECRET_KEY=твой-секрет
```

---

## ✅ Чеклист перед production:

- [ ] JWT_SECRET изменен на сильный случайный ключ
- [ ] CORS_ORIGINS настроен правильно
- [ ] STORE_URL указывает на production домен
- [ ] Email настроен (MAIL_* переменные)
- [ ] WhatsApp номер добавлен
- [ ] S3/R2 для медиа настроен
- [ ] Собственный домен подключен
- [ ] SSL сертификаты активны (автоматически)
- [ ] Создан бэкап базы данных
- [ ] Мониторинг Railway настроен

---

Готово! 🎉 Твой магазин Omega теперь онлайн!
