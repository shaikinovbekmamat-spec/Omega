# Локальный backend и база для демонстрации

Схема демонстрации:

```text
Vercel frontend -> HTTPS tunnel -> localhost:8081 backend -> localhost:5433 PostgreSQL
```

## Запуск базы и backend

Из корня проекта:

```powershell
docker compose up -d postgres backend
docker compose ps
```

Проверка backend:

```powershell
Invoke-WebRequest http://127.0.0.1:8081/actuator/health
```

Остановка:

```powershell
docker compose down
```

Данные PostgreSQL сохраняются в Docker volume `omega_postgres_data`.

## Tunnel

Установи Cloudflare Tunnel или ngrok и запусти tunnel на порт `8081`:

```powershell
cloudflared tunnel --url http://127.0.0.1:8081
```

или:

```powershell
ngrok http 8081
```

Полученный HTTPS-адрес нужно указать в Vercel как `BACKEND_URL`, например:

```text
https://example.trycloudflare.com
```

После изменения переменной сделай redeploy Vercel. Frontend использует `/api`, а Next.js rewrite направит эти запросы на `BACKEND_URL`.

Tunnel должен быть запущен во время демонстрации.
