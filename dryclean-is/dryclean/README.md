# ИСС химчистки «ЧистоДом»

Информационно-справочная система химчистки (курсовой проект).
Трёхзвенная архитектура: HTML/CSS/JS (Bootstrap 5, Chart.js) → REST API на Spring Boot 3 → PostgreSQL.

## Технологии

- Java 17, Spring Boot 3.5 (Web, Security, Data JPA/Hibernate, Validation)
- PostgreSQL 15+ и миграции Flyway (`src/main/resources/db/migration`)
- Фронтенд: статические страницы в `src/main/resources/static`, данные загружаются через `fetch()`
- Bootstrap 5.3 и Chart.js 4 лежат локально в `static/vendor` (интернет для работы сайта не нужен)
- Тесты: JUnit 5, Mockito, Spring Boot Test + MockMvc (H2 в режиме PostgreSQL)

## Запуск

1. Установите JDK 17+ и Maven 3.9+ (или откройте проект в IntelliJ IDEA).
2. Поднимите PostgreSQL:
   - через Docker: `docker compose up -d`
   - или вручную создайте БД `dryclean` и пользователя `dryclean` с паролем `dryclean`:
     ```sql
     CREATE USER dryclean WITH PASSWORD 'dryclean';
     CREATE DATABASE dryclean OWNER dryclean;
     ```
3. Запустите приложение: `mvn spring-boot:run`
4. Откройте http://localhost:8080

Таблицы и демо-данные создаются автоматически миграциями Flyway при первом запуске.
Параметры подключения можно переопределить переменными окружения `DB_URL`, `DB_USER`, `DB_PASSWORD`.

Запуск тестов: `mvn test` (PostgreSQL для тестов не нужен).

## Демо-пользователи (пароль у всех `password123`)

| Роль | Email |
|---|---|
| Администратор | admin@dryclean.ru |
| Приёмщик | reception@dryclean.ru |
| Мастер-технолог | master@dryclean.ru |
| Клиент | client@dryclean.ru (телефон +79000000004) |
| Клиент | anna@dryclean.ru (телефон +79000000005) |

Для отслеживания заказа гостем: номер `DC-00007`, телефон `+79000000004`.

## Сценарий демонстрации

1. Гость смотрит каталог, калькулятор и отслеживает заказ DC-00007.
2. Гость регистрируется и в личном кабинете оформляет онлайн-заявку.
3. Приёмщик во «Входящих» открывает заявку, принимает её, при необходимости редактирует позиции и принимает оплату.
4. Мастер в «Очереди работ» переводит заказ «В работу», затем «Готов».
5. Приёмщик выдаёт заказ клиенту и печатает квитанцию.
6. Администратор смотрит статистику и выгружает CSV.
7. Ошибки: неверные данные в форме (400), чужой раздел (страница 403), несуществующий заказ `/staff/order.html?id=999` (404).

## Структура проекта

```
src/main/java/ru/dryclean
├── model        — JPA-сущности (User, Order, OrderItem, CleaningService, ...)
├── repository   — репозитории Spring Data JPA, агрегирующие запросы статистики
├── dto          — объекты запросов/ответов API с правилами валидации
├── service      — бизнес-логика (заказы, расчёт суммы, переходы статусов, статистика)
├── controller   — REST-контроллеры /api/**
├── security     — Spring Security: сессии, BCrypt, CSRF, роли, CSP
└── exception    — исключения и глобальный обработчик ошибок (JSON 400/401/403/404/409/500)
src/main/resources
├── db/migration — V1 схема БД, V2 демо-данные
└── static       — страницы сайта, css, js (common.js, crud.js, pages/*.js)
```

## Роли и разделы

| Раздел | Кто видит |
|---|---|
| Главная, каталог, калькулятор, отслеживание, контакты, ткани, FAQ, отзывы, «Об авторе» | все |
| Личный кабинет (`/account/`) | клиент |
| Входящие, заказы, оформление заказа, квитанция, клиенты (`/staff/`) | приёмщик, админ |
| Очередь работ, справочник тканей | мастер, админ (очередь — также приёмщику для просмотра) |
| Статистика, пользователи, справочники, модерация отзывов (`/admin/`) | админ |

Права проверяются на сервере (правила URL в `SecurityConfig` + `@PreAuthorize`), фронтенд дополнительно скрывает недоступные элементы.

## Основные REST-эндпоинты

| Метод и путь | Доступ |
|---|---|
| `POST /api/auth/register`, `/login`, `/logout`, `GET /api/auth/me` | все |
| `GET /api/services?category=&q=&minPrice=&maxPrice=&sort=&page=&size=` | все |
| `GET /api/categories`, `/api/fabrics`, `/api/branches`, `/api/faq`, `/api/reviews` | все |
| `GET /api/orders/track?number=&phone=`, `POST /api/callbacks` | все |
| `GET/POST /api/my/orders`, `POST /api/my/orders/{id}/cancel`, `POST /api/my/reviews`, `PUT /api/my/profile` | клиент |
| `GET /api/orders?status=&branch=&from=&to=&client=&number=&sort=&page=&size=`, `GET /api/orders/{id}` | приёмщик, мастер, админ |
| `POST /api/orders`, `PUT /api/orders/{id}`, `POST /api/orders/{id}/payment`, `POST /api/orders/{id}/deliver` | приёмщик, админ |
| `POST /api/orders/{id}/status` | приёмщик, мастер, админ (только допустимые переходы) |
| `/api/customers`, `/api/callbacks/{id}` | приёмщик, админ |
| `POST/PUT/DELETE /api/fabrics` | мастер, админ |
| `/api/services`, `/api/categories`, `/api/branches`, `/api/faq`, `/api/users`, `/api/reviews/all`, `PUT /api/reviews/{id}` | админ |
| `GET /api/stats?from=&to=`, `GET /api/stats/export.csv` | админ |

## Жизненный цикл заказа

`REQUESTED → ACCEPTED → IN_PROGRESS → READY → DELIVERED`, а также `CANCELLED` (из REQUESTED/ACCEPTED)
и `DAMAGED` (из IN_PROGRESS, затем выдача). Каждое изменение пишется в `order_status_history`.
Выдача возможна только после полной оплаты.

Стоимость: `сумма(цена × количество) × 1,5 (если срочно) × (1 − скидка/100)`.
Срок готовности: максимальный срок среди услуг, при срочности — в 2 раза меньше.

## Что заполнить перед сдачей

- Страница «Об авторе» (`src/main/resources/static/about.html`): ФИО, группа, вуз, контакты, опыт, сроки.
