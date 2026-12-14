# Бекенд сервиса Chillroom

Backend CMS мультиформатного медиапортала: статьи, видео и подкасты.

Видеодемонтрацию [можно посмотреть по этой ссылке.](https://drive.google.com/file/d/1MiTmUjKyGDus_pRGOoCTXsZVG7ur13s_/view?usp=drive_link)

Разработчик: Анна Милютина.

## Стек

- Java 21, 
- Spring Boot 4.1 (Web, Data JPA, Security, Cache, Data Redis), 
- PostgreSQL 16, 
- Redis 7,
- JWT (OAuth2 Resource Server), 
- springdoc-openapi (Swagger), 
- JUnit 5 + Mockito, 
- JaCoCo, 
- Docker Compose.

## Возможности

- CRUD для статей, видео и подкастов. У подкаста есть список эпизодов.
- Регистрация и вход по JWT-токену. Читать контент может любой неавторизованный пользователь. Создавать, менять и удалять только зарегистрированный пользователь, причем менять и удалять пользователь может только свой контент.
- Redis:
    - `@Cacheable` / `@CacheEvict` для статей, видео и подкастов (кэши `articles`, `videos`, `podcasts`, TTL 10 минут);
    - атомарные счётчики просмотров на `INCR` (ключи `views:{тип}:{id}`);
    - Sorted Set с рейтингом «Топ-10 за час» (ключи `top:{тип}:{yyyyMMddHH}`, TTL 1 час).
- Метрики (Micrometer, `/actuator/prometheus`)
- Документация API в Swagger.

## Запуск с помощью Docker Compose

Для запуска приложения нужен Docker. Если приложение запущено из IDE, остановите его: порт 8081 должен быть свободен.

```bash
docker compose up --build -d
docker compose ps
```

После старта можно тестировать бэкенд в Swagger:

- API: http://localhost:8081
- Swagger UI: http://localhost:8081/swagger-ui/index.html

Основные команды:
- Остановить контейнер: `docker compose down`.
- Посмотреть логи приложения: `docker compose logs -f app`.



Адреса баз в `application.yml`: Postgres `localhost:5433`, Redis `localhost:6380`.

## Описание API

| Метод | Путь | Описание | Доступ | Успех | Ошибки |
|-------|------|----------|--------|-------|--------|
| POST | /api/auth/register | Регистрация | открыт | 201 | 400, 409 |
| POST | /api/auth/login | Вход, возвращает JWT-токен | открыт | 200 | 400, 401 |
| GET | /api/{type} | Список материалов | открыт | 200 | |
| GET | /api/{type}/{id} | Один материал, каждый запрос увеличивает счётчик просмотров | открыт | 200 | 404 |
| GET | /api/{type}/{id}/views | Число просмотров материала | открыт | 200 | |
| POST | /api/{type} | Создать материал | токен | 201 | 400, 401 |
| PUT | /api/{type}/{id} | Изменить свой материал | токен, только владелец | 200 | 400, 401, 403, 404 |
| DELETE | /api/{type}/{id} | Удалить свой материал | токен, только владелец | 204 | 401, 403, 404 |
| GET | /api/rating/{type} | Топ-10 просматриваемых материалов за текущий час (тип в единственном числе: article, video, podcast) | открыт | 200 | |



## Тесты

- Модульные тесты (Mockito).
- Интеграционные тесты на Postgres и Redis (Testcontainers):

```bash
./gradlew test jacocoTestReport
./gradlew jacocoTestCoverageVerification
```

## Команды для проверки

Проверка кэша @Cacheable:

```bash
ID=1
curl -s -o /dev/null localhost:8081/api/articles/$ID; curl -s -o /dev/null localhost:8081/api/articles
docker compose exec -T redis redis-cli --scan --pattern 'articles::*'
docker compose exec -T redis redis-cli ttl "articles::$ID"
```

Проверка сброса кэша @CacheEvict после PUT или DELETE:

```bash
docker compose exec -T redis redis-cli --scan --pattern 'articles::*'
```

Проверка счётчика просмотров INCR:
```bash
for i in 1 2 3; do curl -s -o /dev/null localhost:8081/api/articles/$ID; done
curl -s localhost:8081/api/articles/$ID/views; echo
docker compose exec -T redis redis-cli get "views:article:$ID"
```

Проверка атомарности счётчика (20 параллельных запросов дают +20 просмотров):
```bash
for i in $(seq 1 20); do curl -s -o /dev/null localhost:8081/api/articles/$ID & done; wait
docker compose exec -T redis redis-cli get "views:article:$ID"
```

Проверка рейтинга ZSET:
```bash
curl -s localhost:8081/api/rating/article; echo
KEY=$(docker compose exec -T redis redis-cli --scan --pattern 'top:article:*' | head -1)
docker compose exec -T redis redis-cli zrevrange "$KEY" 0 9 withscores
docker compose exec -T redis redis-cli ttl "$KEY"
```

Проверка работы при зависшем Redis- ответ 200, просмотры 0, рейтинг пустой:
```bash
docker compose pause redis
curl -s -o /dev/null -w '%{http_code} %{time_total}s\n' localhost:8081/api/articles/$ID
curl -s localhost:8081/api/articles/$ID/views; echo
curl -s localhost:8081/api/rating/article; echo
docker compose unpause redis
```

Проверка health и закрытых служебных эндпоинтов:
```bash
curl -s localhost:8081/actuator/health; echo
curl -s -o /dev/null -w '%{http_code}\n' localhost:8081/actuator/prometheus
curl -s -o /dev/null -w '%{http_code}\n' -X DELETE localhost:8081/actuator/caches
```
Ожидаемо: статус `UP`, затем `401` и `401`.

Проверка метрик 
Пользователь регистрируется, затем повторная регистрация вернёт 409:
```bash
U=demo; P=123456
curl -s -o /dev/null -X POST localhost:8081/api/auth/register -H 'Content-Type: application/json' -d "{\"username\":\"$U\",\"password\":\"$P\"}"
TOKEN=$(curl -s -X POST localhost:8081/api/auth/login -H 'Content-Type: application/json' -d "{\"username\":\"$U\",\"password\":\"$P\"}" | sed -E 's/.*"token":"([^"]+)".*/\1/')
curl -s -H "Authorization: Bearer $TOKEN" localhost:8081/actuator/prometheus | grep -E '^(cache_gets_total|redis_errors_total|lettuce_command_completion_seconds_count)'
```

Проверка хранения в Postgres пользователей и статей:
```bash
docker compose exec -T postgres psql -U chillroom -d chillroom -c "select id, username, left(password,7) as hash from users;"
docker compose exec -T postgres psql -U chillroom -d chillroom -c "select a.id, a.title, u.username from articles a join users u on u.id = a.owner_id;"
```

Проверка подкастов и эпизодов:
```bash
docker compose exec -T postgres psql -U chillroom -d chillroom -c "select p.id, p.title, e.title as episode, e.duration_seconds from podcasts p join episodes e on e.podcast_id = p.id order by p.id, e.id;"
```

Проверка миграций Flyway:
```bash
docker compose exec -T postgres psql -U chillroom -d chillroom -c "select version, description, success from flyway_schema_history;"
```

Проверка настроек Redis в Compose - лимит памяти и политика:
```bash
docker compose exec -T redis redis-cli config get maxmemory
docker compose exec -T redis redis-cli config get maxmemory-policy
```

Проверка тестов:
```bash
./gradlew clean test jacocoTestReport jacocoTestCoverageVerification && python3 /tmp/cov.py
```