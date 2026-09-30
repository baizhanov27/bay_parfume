# Технический аудит BAY Parfume

Дата: 25 сентября 2026. Проверенный commit: `2579e4c`. До аудита рабочее дерево было чистым. Production-код не изменён; добавлены только материалы аудита. Проверка охватывает исходники backend/frontend, DTO, репозитории, все 17 changeset Liquibase, конфигурацию, контейнеры, workflow, тесты и доступную историю Git.

Обозначения доказательств: **код** — подтверждённая ветка исполнения и ограничения; **проба** — дополнительно воспроизведено локальным harness; **условный риск** — дефект проявляется при явно указанной конфигурации. Пробы с моками не считаются проверкой PostgreSQL, браузера или production. Наличие CVE в зависимости не означает автоматически эксплуатацию приложения.

# 1. Executive Summary

**Перед production необходимы исправления.** Основные риски — двойная продажа, восстановление уже списанного остатка, обход отключения сотрудника, неатомарная ротация токенов и обход защиты входа. Успешная сборка эти сценарии не покрывает.

Подтверждённых CRITICAL нет. Зарегистрировано **33 замечания: 9 HIGH, 21 MEDIUM, 3 LOW**. Условные deployment-риски обозначены отдельно в описаниях. Это не утверждение, что все сценарии уже происходили у пользователей.

Проверка сборки и тестов:

| Проверка | Результат |
|---|---|
| `mvnw.cmd clean test` | SUCCESS: 97 тестов, 96 прошли, 1 пропущен, ошибок 0 |
| `mvnw.cmd verify` | SUCCESS; JAR собран; тот же пропуск Testcontainers |
| `npm ci --cache .audit-npm-cache` | SUCCESS, lockfile не изменён |
| `npm run lint` | PASS; это поиск двух запрещённых строк, не полноценный JS-linter |
| `npm test` | 15/15 PASS |
| `npm run build` после чистой установки | PASS, Vite 6.4.3 |
| Дополнительные backend-пробы | 10/10 наблюдений воспроизведены |
| Дополнительные frontend-пробы | 9/9 наблюдений воспроизведены |
| `npm audit --json` | 2 HIGH в dev-зависимостях: nanoid, postcss |
| Docker | CLI есть, daemon недоступен; контейнеры не запускались |
| Поиск секретов в Git | 14 reachable commits, 545 уникальных blobs; совпадений по четырём высокодостоверным шаблонам нет |

Пробы намеренно проверяют **наличие текущего дефекта**. Их зелёный результат означает успешное воспроизведение, а не безопасность приложения. Исходники и способ запуска: [BackendProbes.java:1](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/docs/audit-2026-09-25/BackendProbes.java:1>), [frontend-probes.mjs:1](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/docs/audit-2026-09-25/frontend-probes.mjs:1>), [run-backend-probes.ps1:1](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/docs/audit-2026-09-25/run-backend-probes.ps1:1>).

Архитектура:

- Backend: Java 21, Spring Boot 3.4.2, Spring Framework 6.2.2, Security 6.4.2, Hibernate 6.6.5.Final, Tomcat 10.1.34, Liquibase 4.29.2, PostgreSQL JDBC 42.7.5, JJWT 0.12.5.
- Frontend: vanilla JavaScript, Vite 6.4.3 по lockfile; зависимости приложения отсутствуют, инструменты сборки — devDependencies.
- Database: PostgreSQL 16; один schema/changelog, денежные поля преимущественно NUMERIC(14,2).
- Authentication: JWT access, случайный refresh с SHA-256 в БД, BCrypt; password setup после Telegram-заявки и одобрения ADMIN.
- Authorization: ADMIN/TRADER. Правила маршрутов в SecurityFilterChain; владение продажей/сменой проверяется в сервисах.
- Modules: identity, inventory, sales, cash, expenses, reports, audit, settings; integration/telegram, platform, shared, bootstrap.
- Integrations: Telegram sendMessage/getUpdates/deleteWebhook. Эквайринг отсутствует: CASH/CARD/TRANSFER/MIXED — запись способа уже принятой оплаты.
- Infrastructure: Docker Compose, nginx, Maven Wrapper; единственный workflow выделяет Oracle VM, CI проверки приложения нет.
- Межмодульные связи: sales → cash/inventory/settings/audit/identity; cash → reports/audit/identity; reports → cash/sales/expenses/inventory; identity → audit/NotificationGateway; Telegram → identity. Есть цикл на уровне модулей cash ↔ reports, не найден цикл Spring constructor beans.

CUSTOMER/MANAGER, адреса, wishlist, доставка, промокоды, бонусы, referrals, клиентские заказы отсутствуют. Проверять их как существующие функции и объявлять отсутствие багом было бы неверно.

# 2. Critical Issues

Подтверждённых CRITICAL нет. В частности, не подтверждены удалённое выполнение кода, прямой доступ TRADER к admin API или чтение чужих продаж через смену ID. HIGH H06 может привести к полному захвату доступа при использовании опубликованных значений, но фактическое использование этих значений на сервере не подтверждено.

# 3. High Issues

## H01 [HIGH] Повторный checkout создаёт отдельную продажу

**Файл/компонент:** [app.js:1500](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:1500>), `submitSale`; [app.js:904](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:904>), `renderCart`; [app.js:491](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:491>), `run`.

**Проблема:** ключ создаётся внутри каждого вызова submitSale. Кнопка не учитывает loading; run не запрещает повторный запуск. Смешанная оплата тоже не имеет флага pending.

**Сценарий:** два клика до первого ответа либо успешный commit → потеря HTTP-ответа → повтор пользователем. В обоих случаях идут разные ключи, поэтому backend правомерно сохраняет две продажи и дважды списывает товар.

**Последствия:** завышенная выручка, лишнее списание склада. Это двойная учётная операция; двойное списание банковской карты не заявляется, эквайринга нет.

**Исправление:** сохранять ключ и неизменный payload для одной попытки checkout до однозначного результата, блокировать повторный submit; при неопределённом сетевом результате повторять тот же ключ. **Тест:** двойной клик и потеря ответа после commit → одна продажа/одно списание. **Доказательство:** frontend-проба отправила два запроса с разными ключами при loading=true.

## H02 [HIGH] Изменение карточки или фотографии возвращает проданный товар на склад

**Файл/метод:** [PerfumeService.java:77](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/PerfumeService.java:77>), `update/applyRequest`; [BottleService.java:64](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/BottleService.java:64>), `update/applyRequest`; [app.js:1394](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:1394>), `buildPerfumeRequestBody/buildBottleRequestBody`; [app.js:1436](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:1436>), `chooseAndUploadPhoto`.

**Проблема:** общий PATCH принимает абсолютный stockQuantity из старого UI. update/archive/restore читают без lock; у сущностей нет @Version. Продажа блокирует запись, но блокировка не делает конкурентное незаблокированное чтение актуальным.

**Сценарий:** ADMIN загрузил остаток 100; продавец списал 20; ADMIN заменил фото. UI повторно отправляет 100 и backend сохраняет 100 вместо 80. Одновременное archive/restore тоже способно записать старый snapshot через обычный Hibernate UPDATE.

**Последствия:** расхождение физического и учётного склада, последующие продажи несуществующего остатка.

**Исправление:** убрать stock из DTO редактирования метаданных/изображения, отдельная складская команда; @Version с версией от клиента либо согласованные locks для всех writers. Для инвентаризации — отдельный контракт expectedVersion + targetQuantity. **Тест:** продажа между GET карточки и PATCH фото; конкурентные sale/update/archive. **Доказательство:** код и frontend-проба повторной отправки stock=100.

## H03 [HIGH] Password setup отменяет отключение сотрудника

**Файл/метод:** [AuthService.java:128](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/AuthService.java:128>), `setupPassword`; [WorkerService.java:39](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/WorkerService.java:39>), `updateStatus`; [PasswordSetupTokenRepository.java:10](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/persistence/PasswordSetupTokenRepository.java:10>).

**Проблема:** валидная неиспользованная ссылка безусловно устанавливает ACTIVE. Отключение не отзывает setup token. Чтение токена не блокируется, usedAt не изменяется условным атомарным UPDATE.

**Сценарий:** заявку одобрили; до установки пароля ADMIN отключил учётную запись; владелец ссылки в пределах 24 часов задаёт пароль и получает ACTIVE. Две одновременные установки пароля также могут прочитать один unused token и записать разные пароли.

**Последствия:** обход решения администратора; при гонке — пароль зависит от последнего commit.

**Исправление:** разрешать setup только из PENDING_PASSWORD, атомарно потреблять токен и блокировать пользователя; при disable отзывать setup/refresh tokens. **Тест:** DISABLED + валидная ссылка → отказ без изменения статуса; два setup → ровно один успех. **Доказательство:** backend-проба воспроизвела DISABLED → ACTIVE.

## H04 [HIGH] Refresh rotation не обеспечивает однократное использование

**Файл/метод:** [AuthService.java:73](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/AuthService.java:73>), `refresh`; [RefreshTokenRepository.java:10](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/persistence/RefreshTokenRepository.java:10>); [RefreshToken.java:17](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/domain/RefreshToken.java:17>).

**Проблема:** findByTokenHash → проверка revokedAt → save не защищены lock/version/условным UPDATE. Уникальность token_hash относится к значению, а не к числу преемников. Семейства токенов и отзыва преемника при replay нет.

**Сценарий:** два запроса одновременно читают старый неотозванный refresh. Оба отзывают его и получают разные новые пары. При последовательном replay старый токен отклоняется, но уже выданный злоумышленнику преемник остаётся действующим.

**Последствия:** компрометация refresh может продолжаться после обнаружения повторного использования.

**Исправление:** атомарное потребление, family/session id, отзыв семейства при replay; согласовать с frontend single-flight. **Тест:** PostgreSQL barrier-тест N параллельных refresh → один successor; replay → family revoked. **Доказательство:** код и два успешных вызова с независимыми мок-snapshot; реальная конкурентная транзакция PostgreSQL не запускалась.

## H05 [HIGH] Rate limit обходится заголовком и преждевременно очищается

**Файл/метод:** [RequestUtils.java:11](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/web/RequestUtils.java:11>), `clientIp`; [nginx.conf:22](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/nginx.conf:22>); [RateLimitService.java:35](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/security/RateLimitService.java:35>), `checkLogin/check/cleanupExpired`.

**Проблема:** приложение доверяет первому X-Forwarded-For; nginx использует proxy_add_x_forwarded_for и сохраняет присланное клиентом начало. Дополнительно общая карта очищается TTL текущего типа запроса: Telegram с окном 1 минута удаляет login-записи старше 2 минут, хотя их окно 15 минут.

**Сценарий:** один источник меняет X-Forwarded-For и получает новые лимиты для одного email. Даже без подмены Telegram-запрос через 3 минуты удаляет ещё действующую блокировку входа. Проверка лимита Telegram выполняется до проверки секрета.

**Последствия:** обход brute-force защиты и подделка IP в аудите; глобальный synchronized cleanup также сканирует растущую карту на каждый запрос.

**Исправление:** доверенные proxy-hop правила, очистка входного заголовка на публичной границе; индивидуальный expiresAt; лимиты по IP и аккаунту, bounded/distributed store при нескольких экземплярах. **Тест:** смена XFF не обновляет квоту; Telegram не удаляет login window. **Доказательство:** обе ветки воспроизведены backend-пробами.

## H06 [HIGH] Production-валидатор принимает секреты из публичного шаблона

**Файл/метод:** [.env.server.example:21](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/.env.server.example:21>), [AppSecurityStartupValidator.java:37](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/config/AppSecurityStartupValidator.java:37>), `run`; [InitialAdminSeeder.java:65](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/bootstrap/InitialAdminSeeder.java:65>), `seedUser`; [JwtService.java:37](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/security/JwtService.java:37>).

**Проблема:** запрещён только дефолт из application.yml, но другой известный JWT placeholder из .env.server.example проходит проверку длины. Публичный placeholder пароля ADMIN тоже проходит. Seeder имеет @Order(1), а security validators без Order выполняются позже.

**Сценарий:** оператор копирует template, задаёт обязательные Telegram secrets и оставляет JWT/initial password. Приложение проходит проверки. Зная ключ и email существующего ADMIN, можно подписать собственный access token. Иная невалидная конфигурация может остановить приложение уже после создания initial user.

**Последствия:** захват аккаунтов при использовании шаблонных секретов; startup fail не гарантирует отсутствие записей в БД.

**Исправление:** fail-closed для всех example/default значений; выдача уникальных секретов при deployment; проверки конфигурации до seeders; bootstrap credentials не требовать при каждом последующем запуске. **Тест:** оба published placeholders отклоняются до любой записи. **Доказательство:** production validator принял шаблон в пробе. Локальные .env/.env.server используют другие JWT; эксплуатацию действующего сервера **не могу подтвердить**.

## H07 [HIGH] Используемый BCrypt имеет подтверждённую CVE

**Файл/компонент:** [pom.xml:12](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/pom.xml:12>), Spring Boot BOM; [SecurityConfig.java:64](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/config/SecurityConfig.java:64>), PasswordEncoder; [PasswordSetupRequest.java:7](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/dto/PasswordSetupRequest.java:7>).

**Проблема:** resolved spring-security-crypto 6.4.2 входит в диапазон CVE-2025-22228. DTO не ограничивает верхнюю длину пароля.

**Сценарий:** сохранён пароль с 72 одинаковыми ASCII-символами префикса и суффиксом A; matches принимает тот же префикс с суффиксом B. Это не утверждение о возможности угадать неизвестный 72-символьный префикс.

**Последствия:** фактическое сравнение отличается от введённого пользователем полного пароля.

**Исправление:** обновить согласованный Spring Boot/Security BOM до поддерживаемой исправленной линии; определить политику длины в байтах UTF-8 и тесты Unicode. Не ограничиваться старым минимальным патчем 6.4.4 без проверки последующих advisories. **Тест:** разные длинные пароли не считаются равными. **Доказательство:** реальный BCrypt из classpath воспроизвёл matches=true; [официальный advisory Spring](https://spring.io/security/cve-2025-22228/).

## H08 [HIGH] Поставляемый server deployment передаёт учётные данные по HTTP

**Файл/конфигурация:** [nginx.conf:2](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/nginx.conf:2>), [docker-compose.server.yml:74](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/docker-compose.server.yml:74>), [.env.server.example:5](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/.env.server.example:5>), [DEPLOY_TEMP_SERVER.md:159](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/DEPLOY_TEMP_SERVER.md:159>).

**Проблема:** nginx слушает только HTTP/80; шаблон и временная инструкция используют http://SERVER_IP. TLS termination не реализован конфигурацией репозитория, HTTP→HTTPS redirect отсутствует.

**Сценарий:** развернуть поставляемый compose напрямую в публичной сети и войти либо открыть setup-ссылку.

**Последствия:** наблюдатель/атакующий на сетевом пути может получить пароль, JWT, refresh или setup token.

**Исправление:** HTTPS proxy/ingress, сертификат, redirect и согласованный FRONTEND_ORIGIN; HSTS после проверки HTTPS. **Тест:** внешний HTTP не принимает login, HTTPS валиден, ссылки Telegram https. **Доказательство:** конфигурация; наличие внешнего TLS proxy на реальном сервере **не могу подтвердить**. Если он уже есть, этот deployment-риск снимается проверкой его настройки.

## H09 [HIGH] Checkout записывает сумму, отличную от показанной кассиру

**Файл/метод:** [app.js:1786](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:1786>), `addToCart`; [app.js:1500](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:1500>), `submitSale`; [SaleService.java:209](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/application/SaleService.java:209>), `createPerfumeSaleItem` и строка 246 для bottle.

**Проблема:** корзина хранит копию цены, загрузка каталога не синхронизирует её. Backend правильно берёт актуальную цену из БД, но не проверяет согласованную клиентом сумму/версию цены.

**Сценарий:** кассир видит 100 и принимает наличные; ADMIN меняет цену на 150; checkout сохраняет CASH=150. Для MIXED вместо молчаливого расхождения будет ошибка суммы частей.

**Последствия:** фактическая оплата не совпадает с выручкой и ожидаемой наличностью.

**Исправление:** серверный quote или expectedTotal/priceVersion с обязательным подтверждением изменения; цену клиента нельзя использовать как источник истины. **Тест:** изменение цены/скидочного лимита между добавлением и checkout → конфликт/новое подтверждение до продажи. **Доказательство:** полный путь UI→DTO→SaleService.

# 4. Medium Issues

## M01 [MEDIUM] Frontend теряет действующий refresh и конкурирует сам с собой

**Файл/метод:** [apiClient.js:44](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/api/apiClient.js:44>), `refreshAccessToken/request`; [app.js:527](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:527>), `loadWorkspace`.

**Проблема:** refresh исключён для всех /auth/*, включая /auth/me; отсутствует общий refresh Promise. state.token не обновляется после refresh, а loadWorkspace сохраняет его обратно.

**Сценарий:** открыть приложение после истечения access → /auth/me 401 стирает ещё действующий refresh. Несколько параллельных 401 запускают несколько ротаций; поздний отказ стирает успешную сессию. После успешной ротации ручное обновление может вернуть старый access в storage.

**Последствия:** лишние logout/refresh, потеря незавершённой работы. **Исправление:** исключать только login/refresh/logout/setup, single-flight refresh и единый источник auth-state. **Тест:** reload с истёкшим access; 5 конкурентных 401; multi-tab. **Доказательство:** первые два сценария воспроизведены frontend-пробами.

## M02 [MEDIUM] Имя продавца вставляется как HTML в детали продажи

**Файл/метод:** [app.js:1544](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:1544>), `showSaleDetail`; [app.js:1041](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:1041>), `metricCard`; [RegistrationService.java:177](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java:177>).

**Проблема:** fullName проходит регистрацию как произвольный текст и передаётся metricCard без escapeHtml; значение попадает в innerHTML.

**Сценарий:** одобренный сотрудник имеет имя с `<img src=x onerror="globalThis.auditXss=1">`; ADMIN открывает его продажу.

**Последствия:** подтверждённая stored HTML injection. Без CSP, например при Vite serve, обработчик может исполнять JavaScript с доступом к localStorage. Поставляемый nginx CSP запрещает inline handlers, поэтому обход этого CSP/исполнение в production **не могу подтвердить**; это причина уровня MEDIUM, а не безусловного HIGH XSS.

**Исправление:** текстовые DOM-узлы либо escapeHtml всех текстовых аргументов metricCard; HttpOnly refresh уменьшит последствия возможного XSS. **Тест:** исходный payload отображается текстом в реальном браузере под production CSP. **Доказательство:** проба обнаружила сырой HTML в итоговом шаблоне.

## M03 [MEDIUM] Audit не сохраняет неудачные попытки входа

**Файл/метод:** [AuthService.java:54](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/AuthService.java:54>), `login/refresh/ensureUserCanAuthenticate`; [AuditLogService.java:33](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/audit/application/AuditLogService.java:33>), `log`.

**Проблема:** audit использует MANDATORY и участвует в той же транзакции. После записи LOGIN_FAILED, LOGIN_DISABLED или AUTH_REFRESH_TOKEN_REJECTED выбрасывается ApiException — RuntimeException.

**Сценарий:** неверный пароль → INSERT audit → исключение → rollback обоих действий. Unit-тест verify(log) доказывает вызов, а не сохранение.

**Последствия:** журнал не показывает попытки перебора/replay. **Исправление:** отдельная транзакция/канал для security failures; успешные финансовые события оставлять атомарными с операцией. **Тест:** вызов через Spring proxy и реальная БД, после 401 запись существует. **Доказательство:** границы транзакций и иерархия исключения; persistence-проверка не выполнена.

## M04 [MEDIUM] Ошибки клиентского запроса превращаются в HTTP 500

**Файл/метод:** [GlobalExceptionHandler.java:76](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/web/GlobalExceptionHandler.java:76>), `handleUnexpected`; [SaleRequest.java:32](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/dto/SaleRequest.java:32>), поле items; [SaleService.java:325](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/application/SaleService.java:325>), `validateUniqueItems`.

**Проблема:** отсутствуют обработчики HttpMessageNotReadableException, MissingRequestHeaderException, MissingServletRequestParameterException и ряда стандартных MVC ошибок. @Valid не запрещает null-элемент списка.

**Сценарий:** malformed JSON, неизвестный enum в JSON, отсутствующий Idempotency-Key/date → generic 500; items:[null] проходит Bean Validation и разыменовывается.

**Последствия:** неверный API-контракт, ошибочные повторные запросы и ложные server alerts. **Исправление:** корректный ResponseEntityExceptionHandler/явные 400/405/415 handlers; `List<@NotNull @Valid SaleItemRequest>`, ограничение размера. **Тест:** указанные запросы → 400, неверный метод → 405. **Доказательство:** три 500 и принятие null-элемента воспроизведены MockMvc/Validator.

## M05 [MEDIUM] DTO допускают данные, которые не помещаются в схему

**Файл/поля:** [ExpenseRequest.java:10](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/expenses/dto/ExpenseRequest.java:10>), title/category/comment/amount; [TelegramRegistrationRequest.java:14](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/dto/TelegramRegistrationRequest.java:14>), email/chatId; [db.changelog-master.yaml:25](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/db.changelog-master.yaml:25>), [db.changelog-master.yaml:79](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/db.changelog-master.yaml:79>).

**Проблема:** Expense не ограничивает строки 160/80/500; registration разрешает email до 180 и chatId до 80 при VARCHAR(160)/VARCHAR(64). Денежные DTO имеют min, но не @Digits/верхний предел NUMERIC(14,2).

**Сценарий:** email 170 символов, title 161, сумма 10^12 или цена в пределах колонки, но sale total после умножения вне её предела.

**Последствия:** запрос проходит API validation и падает на persistence; generic 409/500 вместо понятной 400, транзакция откатывается. Точный SQL→HTTP для всех numeric overflow без PostgreSQL **не могу подтвердить**.

**Исправление:** единые ограничения DTO/entity/migration, в том числе итогов вычислений и UTF-8 длины пароля. **Тест:** max-1/max/max+1, очень длинные строки, цены/количества на границе; отсутствие записи при отказе. **Доказательство:** явные несовпадающие лимиты.

## M06 [MEDIUM] Расходы изменяют отчёт уже закрытой смены

**Файл/метод:** [ExpenseService.java:53](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/expenses/application/ExpenseService.java:53>), `create`; [CashShiftService.java:88](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/cash/application/CashShiftService.java:88>), `close`; [ReportService.java:165](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/reports/application/ReportService.java:165>), `getCashShiftReport`.

**Проблема:** расход ищет открытую смену по автору без row lock. ADMIN, не открывавший текущую смену, создаёт расход без cashShiftId. Отчёт использует все расходы временного интервала только если связанных расходов вообще нет.

**Сценарий:** расход ADMIN прочитал OPEN; параллельный close сохранился и отправил итог; расход commit позже → повторный отчёт изменился. Другой пример: смену открыл ADMIN A, расход A связан, расход B не связан; fallback выключен и расход B исчезает из расчёта смены.

**Последствия:** нестабильная ожидаемая касса, пропуск/неявное включение затрат. **Исправление:** явный выбор смены и источника денег, тот же lock при расходе/закрытии, детерминированные связи вместо fallback по пустоте. **Тест:** close/expense barrier; два ADMIN, связанные и несвязанные расходы. **Доказательство:** код; реальная DB-гонка не запускалась.

## M07 [MEDIUM] Frontend и backend относят операции к разным дням

**Файл/метод:** [formatters.js:63](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/shared/lib/formatters.js:63>), `formatDate`; [app.js:178](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:178>), `isWithinDateRange`; [ReportService.java:57](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/reports/application/ReportService.java:57>); [CashShiftService.java:34](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/cash/application/CashShiftService.java:34>).

**Проблема:** UI фильтрует по UTC через toISOString; backend считает business-time-zone; смены и индекс даты жёстко используют Asia/Bishkek.

**Сценарий:** продажа 25 сентября в 01:00 +06:00 учитывается backend за 25-е, но UI показывает её в деталях 24-го. Изменение BUSINESS_TIME_ZONE не меняет нумерацию смен.

**Последствия:** сумма отчёта не сходится со списком операций. **Исправление:** единая бизнес-дата от API/общая зона и миграция соответствующего индекса. **Тест:** обе стороны полуночи, другая зона, 29 февраля. **Доказательство:** преобразование даты воспроизведено.

## M08 [MEDIUM] BETWEEN дважды включает границу соседних отчётов

**Файл/метод:** [ReportService.java:58](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/reports/application/ReportService.java:58>), `getDailyReport/getPeriodReport`; [SaleRepository.java:19](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/persistence/SaleRepository.java:19>), [ExpenseRepository.java:15](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/expenses/persistence/ExpenseRepository.java:15>).

**Проблема:** end — начало следующего дня, а derived Between включает обе границы.

**Сценарий:** операция ровно в 00:00 следующего дня попадает в оба дневных отчёта. В period total она может попасть, но dailyBreakdown для следующего дня уже не создаётся.

**Последствия:** двойной учёт и несовпадение total/breakdown на граничных timestamps. **Исправление:** `createdAt >= start AND createdAt < end`. **Тест:** запись ровно end и ±1 микросекунда на PostgreSQL. **Доказательство:** методы repository и передаваемые границы; SQL live не измерялся.

## M09 [MEDIUM] Upgrade может навсегда оставить кассу без глобального ограничения

**Файл/changeset:** [db.changelog-master.yaml:450](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/db.changelog-master.yaml:450>), `012-single-open-cash-shift-guard`; [CashShiftService.java:63](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/cash/application/CashShiftService.java:63>), `open`.

**Проблема:** при наличии более одной OPEN смены индекс просто не создаётся, но changeset успешно завершается. После ручного закрытия лишних смен он уже не повторится.

**Сценарий:** база периода changeset 010 допускает несколько открытых смен. Upgrade проходит через 012 с ними и остаётся без глобального guard. Проверка existsByStatus не атомарна; конкурирующие открытия могут пройти её. Индекс daily number частично мешает одинаковым номерам, но не заменяет ограничение OPEN, например при пересечении бизнес-полуночи.

**Последствия:** сервисное правило одной кассы не гарантировано БД. **Исправление:** fail migration с понятной precondition либо явная процедура устранения конфликтов и безусловное создание индекса новым changeset. **Тест:** upgrade fixture с двумя OPEN; индекс существует или migration блокируется. **Доказательство:** SQL.

## M10 [MEDIUM] TestDataSeeder сломан на чистой схеме и сбрасывает флаконы на повторном запуске

**Файл/метод:** [TestDataSeeder.java:71](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/bootstrap/TestDataSeeder.java:71>), `run`; [TestDataSeeder.java:182](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/bootstrap/TestDataSeeder.java:182>), `activeBottle`; [TestDataSeeder.java:231](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/bootstrap/TestDataSeeder.java:231>), `createSale`.

**Проблема:** создаваемая Sale не получает cashAmount/nonCashAmount, а SaleItem — itemType; поля NOT NULL. ensureBottleTestData выполняется до проверки маркера и перезаписывает stock, цены и статус существующих BTL-*.

**Сценарий:** APP_SEED_TEST_DATA=true на чистой БД → startup error при сохранении тестовой продажи. На БД с существующим маркером повторный запуск возвращает проданные/архивные флаконы к тестовым значениям.

**Последствия:** незапускаемый demo либо искажение данных при ошибочном включении в рабочем окружении. В локальном .env seed=true; production protection для этого флага нет, server example задаёт false.

**Исправление:** заполнить обязательные поля, marker до любых мутаций, insert-only/idempotent fixtures, запрет seed в production. **Тест:** fresh-schema seed и повтор после продажи/архивации. **Доказательство:** код + NOT NULL; локальная БД не запускалась.

## M11 [MEDIUM] Конкурентные администраторы могут оставить систему без ADMIN

**Файл/метод:** [WorkerService.java:39](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/WorkerService.java:39>), `updateStatus`; строки 65/102, `updateRole/preventLastActiveAdminDisable`; [UserRepository.java:23](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/persistence/UserRepository.java:23>).

**Проблема:** count ACTIVE ADMIN и последующее изменение не сериализованы; @Version нет.

**Сценарий:** два ADMIN одновременно отключают или понижают друг друга. Оба видят count=2, self-check проходит, после commit активных администраторов нет.

**Последствия:** потеря административного доступа, ручное восстановление. **Исправление:** сериализация проверки глобального инварианта общей блокировкой/правильно обработанным SERIALIZABLE. Lock только изменяемого пользователя недостаточен. **Тест:** два разных ADMIN, barrier после count → сохраняется хотя бы один. **Доказательство:** код; live concurrency не выполнена.

## M12 [MEDIUM] Approve и reject одной заявки не атомарны

**Файл/метод:** [RegistrationService.java:98](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java:98>), `approve`; строка 139, `reject`; [RegistrationRequestRepository.java:10](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/persistence/RegistrationRequestRepository.java:10>), [RegistrationRequest.java:19](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/domain/RegistrationRequest.java:19>).

**Проблема:** обычный findById, проверка PENDING, save; ни version, ни lock.

**Сценарий:** два ADMIN читают PENDING; один создаёт пользователя и setup token, другой сохраняет REJECTED последним.

**Последствия:** заявка отклонена, а созданный пользователь может активироваться; взаимоисключающие уведомления. UNIQUE email защищает от двух одинаковых пользователей, но не от approve/reject.

**Исправление:** lock или conditional transition PENDING→decision в общей транзакции. **Тест:** concurrent approve/reject → один успех, другой 409, согласованные user/token/status. **Доказательство:** код.

## M13 [MEDIUM] Сетевые уведомления выполняются до commit и удерживают бизнес-блокировки

**Файл/метод:** [SaleService.java:174](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/application/SaleService.java:174>), `create`; [CashShiftService.java:111](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/cash/application/CashShiftService.java:111>), `close`; [RegistrationService.java:134](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java:134>), `approve`; [TelegramBotService.java:76](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramBotService.java:76>), `sendMessage`.

**Проблема:** синхронный RestClient вызывается внутри транзакций. Явных connect/read timeouts нет; исключения проглатываются после warning. Доставка/повтор отсутствуют.

**Сценарий:** Telegram медленный → sale удерживает lock смены и склада, остальные продажи/закрытие ждут. Уведомление доставлено, затем commit откатился → ложное событие. Отправка setup-ссылки не удалась → заявка уже APPROVED, повтор approve запрещён, повторной выдачи ссылки нет.

**Последствия:** задержки кассы, ложные уведомления, сотрудник не может завершить регистрацию. **Исправление:** transactional outbox, bounded timeout/retry, отправка после commit; команда перевыпуска setup token с отзывом старого. **Тест:** timeout/500 Telegram, rollback после подготовки уведомления, повторная доставка без дубликатов. **Доказательство:** код; живой Telegram не вызывался.

## M14 [MEDIUM] Telegram-диалог принимает данные, которые невозможно завершить

**Файл/метод:** [TelegramUpdateRouter.java:105](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramUpdateRouter.java:105>), `handleFullName`; строка 196, `handleEmail`; [RegistrationService.java:173](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java:173>), `validateTelegramRegistrationRequest`.

**Проблема:** промежуточная валидация имени проверяет только min=3, email — наличие @ и min=5. Финальная требует имя ≤120 и email с доменом/точкой. В сессии VARCHAR(160), ограничения верхней длины раньше сохранения нет.

**Сценарий:** имя длиной 130 либо `a@bbb` принято до шага ROLE, где создание заявки всегда отклоняется; исправить поле на этом шаге нельзя без cancel/restart. Строка >160 может вызвать ошибку БД после отправленного следующего prompt.

**Последствия:** застревание регистрации и ложное подтверждение шага. Catch ApiException из другого @Transactional-сервиса не снимает rollback-only внешней транзакции; возможен UnexpectedRollbackException при завершении handle.

**Исправление:** общий валидатор на каждом шаге, возврат к конкретному полю, ограничение размеров, корректные границы транзакций. **Тест:** 120/121/160/161 символ, неверный email, duplicate email через настоящий Spring proxy. **Доказательство:** код и схема; proxy/DB integration не выполнена.

## M15 [MEDIUM] Long polling подтверждает update до успешной обработки

**Файл/метод:** [TelegramLongPollingService.java:78](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramLongPollingService.java:78>), `handleUpdateSafely`.

**Проблема:** nextOffset повышается до вызова router; при RuntimeException ошибка лишь логируется. Offset хранится только в памяти; webhook не имеет dedup по update_id.

**Сценарий:** transient DB error на контакте/завершении регистрации → следующий getUpdates передаёт больший offset, update больше не доставляется. Повтор webhook способен продвинуть шаг повторно, так как update_id не фиксируется.

**Последствия:** потеря сообщения или повторная обработка шагов. **Исправление:** durable inbox/update_id, фиксация после commit, отдельная стратегия poison updates, retry/dead letter. **Тест:** сбой обработки, restart и повтор одного update. **Доказательство:** порядок строк и отсутствие хранилища processed updates.

## M16 [MEDIUM] Чтение рабочего пространства не ограничено и масштабируется по всей истории

**Файл/метод:** [SaleService.java:66](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/application/SaleService.java:66>), `findAll/toResponse`; [AuditLogService.java:26](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/audit/application/AuditLogService.java:26>), `findAll`; [PerfumeService.java:35](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/PerfumeService.java:35>), [BottleService.java:33](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/BottleService.java:33>); [app.js:539](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:539>); [SaleItemRepository.java:12](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/persistence/SaleItemRepository.java:12>).

**Проблема:** endpoints возвращают все записи; пагинация только в браузере. На каждую sale выполняется отдельный findAllBySaleId и до двух запросов товаров; смены/пользователи дополнительно читаются по id с возможным reuse first-level cache. Индекс sale_items(sale_id) в changelog отсутствует. Каталог возвращает TEXT/base64 каждого изображения до 5 MiB decoded.

**Сценарий:** N продаж → как минимум N item-запросов сверх списка; без индекса повторные scans sale_items. 100 фотографий максимального размера — около 667 MiB base64 без учёта JSON/дублирования памяти. loadReport дополнительно запрашивает /sales.

**Последствия:** большие ответы, memory/latency, недоступность кассы на выросшей базе. **Исправление:** server pagination/filtering, batch/projection read model, индекс sale_id, отдельные thumbnail/media endpoints. **Тест:** representative dataset + SQL count/EXPLAIN, лимиты payload/heap/p95. **Доказательство:** код и отсутствие индекса; приведены оценки, не измеренные production-метрики.

## M17 [MEDIUM] Инвентаризация использует устаревшую дельту и не принимает нулевой факт

**Файл/метод:** [app.js:2259](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:2259>), stock-form handler; [app.js:2246](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:2246>), bottle-stock-form; [BottleStockAdjustmentRequest.java:10](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/dto/BottleStockAdjustmentRequest.java:10>); [PerfumeService.java:142](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/PerfumeService.java:142>).

**Проблема:** perfume INVENTORY вычисляет target−oldStock в браузере, затем backend прибавляет delta к актуальному остатку. Поля и Math.max(1) запрещают target=0; bottle DTO тоже @Min(1).

**Сценарий:** форма открыта при 100, продажа уменьшила до 80, оператор вводит фактические 90; UI отправляет -10 и БД становится 70. Нулевой фактический остаток нельзя установить штатной операцией INVENTORY.

**Последствия:** неправильный склад даже при корректной row lock. **Исправление:** отправлять operation/targetQuantity/expectedVersion; вычислять инвентаризацию на сервере; разрешить 0 для INVENTORY и >0 для приход/списание. **Тест:** изменение между открытием формы и submit, факт 0, неизменный факт. **Доказательство:** арифметика и DTO.

## M18 [MEDIUM] Ошибка отчёта маскируется чужими итогами

**Файл/метод:** [app.js:630](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:630>), `loadTopReport`; строка 643, `loadReport`; строка 1086, `renderReportAnalysis`; строка 1112, `renderTopPerfumesPanel`.

**Проблема:** ошибки period ловятся с возвратом null; UI подставляет дневной отчёт под заголовок выбранного периода. При ошибке topReport берётся periodReport с потенциально другими датами.

**Сценарий:** отчёт за месяц вернул 500/400, daily успешно вернул один день; карточки выглядят как месячная выручка. Для top с отдельным диапазоном показываются данные общего диапазона.

**Последствия:** финансовые решения по неверному периоду без явного сообщения об ошибке. **Исправление:** состояние data/error/loading и диапазон для каждого отчёта, без неявной замены; защита от out-of-order responses. **Тест:** daily=200, period=500; смена диапазонов с переставленным порядком ответов. **Доказательство:** подстановка дневной суммы воспроизведена.

## M19 [MEDIUM] Проверки релиза не обнаруживают уже воспроизведённые дефекты

**Файл/тесты:** [frontend-smoke.test.mjs:43](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/tests/frontend-smoke.test.mjs:43>), idempotency test; [lint.mjs:5](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/scripts/lint.mjs:5>); [CashShiftRepositoryConcurrencyTest.java:32](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/modules/cash/persistence/CashShiftRepositoryConcurrencyTest.java:32>); [oracle-capacity-retry.yml:1](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/.github/workflows/oracle-capacity-retry.yml:1>); [pom.xml:108](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/pom.xml:108>).

**Проблема:** smoke проверяет наличие строки Idempotency-Key, не одну продажу. Auth unit tests мокируют audit/repositories, не commit/rollback. Единственный PostgreSQL test автоматически skippedWithoutDocker. CI build/test/security workflow отсутствует.

**Сценарий:** clean test/verify и 15 frontend tests зелёные одновременно с H01/H03/H04/M03. Без Docker релиз не блокируется пропуском проверки миграций.

**Последствия:** ложное основание для допуска к релизу. **Исправление:** обязательный CI с PostgreSQL, MVC security matrix, UI behavior tests; отдельный release profile, где пропуск DB-тестов — failure; настоящий linter. **Тест:** pipeline падает при внесении перечисленных регрессий и отсутствии Docker. **Доказательство:** реальные результаты команд и структура тестов. Это риск контроля качества, а не самостоятельный exploit.

## M20 [MEDIUM] При отключённом Telegram setup token попадает в журнал

**Файл/метод:** [TelegramBotService.java:77](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramBotService.java:77>), `sendMessage`; [RegistrationService.java:133](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java:133>), `approve/buildPasswordSetupLink`.

**Проблема:** отсутствие chatId или botToken приводит к логированию полного message. Сообщение approve содержит действующую одноразовую ссылку. Исключения RestClient также логируются целиком через getMessage; они требуют отдельной redaction, поскольку Telegram token используется в URL.

**Сценарий:** approve при пустом botToken → полный password setup token в INFO logs на срок до 24 часов. Читатель логов получает возможность установить пароль ещё не активированного пользователя.

**Последствия:** credential leakage через logging. **Исправление:** структурированные события без message/body/token-bearing URLs, redaction, статус доставки вместо вывода ссылки. **Тест:** capture logs при approve без бота/ошибке сети — секретных значений нет. **Доказательство:** прямая передача строки; фактическое наличие утёкших токенов в production-логах **не могу подтвердить**.

## M21 [MEDIUM] Backfill номера смены использует другую часовую зону, чем UNIQUE индекс

**Файл/changeset:** [db.changelog-master.yaml:436](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/db.changelog-master.yaml:436>), `011-mobile-ux-ml-sales-and-daily-shift-number`.

**Проблема:** ROW_NUMBER partition использует opened_at::date в timezone соединения PostgreSQL, а индекс — `(opened_at AT TIME ZONE 'Asia/Bishkek')::date`.

**Сценарий:** на соединении UTC старые смены 24 сентября 20:00Z и 25 сентября 01:00Z получают обе номер 1 по разным UTC-дням, но обе принадлежат 25 сентября по Bishkek. Создание unique index конфликтует.

**Последствия:** upgrade существующей БД может не завершиться, хотя fresh schema проходит. **Исправление:** одна явная timezone в backfill и индексе, upgrade fixtures с ночными сменами. **Тест:** две приведённые записи на схеме до 011 → корректные уникальные номера. **Доказательство:** SQL и конкретный набор timestamps; migration runtime не запускался.

# 5. Low Issues

## L01 [LOW] Контейнеры не задают непривилегированного пользователя приложения

**Файл:** [Dockerfile:18](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/Dockerfile:18>), [Dockerfile:20](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/Dockerfile:20>), [docker-compose.server.yml:29](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/docker-compose.server.yml:29>). **Компонент:** runtime images.

**Проблема/сценарий:** USER не задан; Java запускается от пользователя базового image (типично root), nginx master требует проверки с cap_drop=ALL/read_only. **Последствия:** увеличенная область последствий компрометации; запускаемость nginx в этих условиях не подтверждена Docker-тестом. **Исправление:** explicit non-root UID, writable runtime dirs и непривилегированный порт. **Тест:** собрать/запустить контейнер, проверить UID, health и права. Read-only FS/no-new-privileges/cap_drop уже уменьшают риск. Digest образов не закреплён — отдельная задача воспроизводимости, не доказанная уязвимость.

## L02 [LOW] Неожиданные ошибки теряют диагностический контекст

**Файл/метод:** [GlobalExceptionHandler.java:77](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/web/GlobalExceptionHandler.java:77>), `handleUnexpected`; [JwtAuthenticationFilter.java:54](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/security/JwtAuthenticationFilter.java:54>), catch RuntimeException.

**Проблема/сценарий:** generic handler не пишет exception/correlation ID; JWT filter скрывает также ошибки UserRepository как отсутствие аутентификации. При сбое БД часть запросов выглядит как 401, а причина не сохраняется этим кодом. **Последствия:** трудно отличить атаку/невалидный token от аварии инфраструктуры. **Исправление:** отдельная обработка JwtException, безопасное server-side logging + request id, метрики зависимостей. **Тест:** repository throws → корректная server error/diagnostic event без секретов. Клиенту stacktrace отдавать не нужно.

## L03 [LOW] Интерфейс показывает неверные локальные итоги и лимиты

**Файл/компонент:** [app.js:825](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:825>), `renderCash`; строка 635, `loadReport`; строка 1331, `renderProfile`; [catalog.js:41](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/features/inventory/catalog.js:41>), `itemMaxVolume`; [SaleItemRequest.java:15](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/dto/SaleItemRequest.java:15>).

**Проблема/сценарий:** TRADER не загружает shiftReport, но «продажи смены» берутся только из него и остаются 0. У ADMIN «Мои продажи» включает чужую запись с таким же fullName даже при разных id. Bottle UI допускает stock>5000, backend quantity ограничен 5000. **Последствия:** неверный UI и предсказуемый отказ корректно заполненной по UI формы; backend IDOR этим не доказан. **Исправление:** безопасный персональный shift summary, сравнение только userId, единые quantity limits. **Тест:** продавец с продажей, однофамильцы, bottle quantity=5000/5001. Последние два дефекта воспроизведены frontend-пробами.

# 6. Security

Проверены вход, setup, refresh/logout, JWT filter, route authorization, владение sale/shift, CORS, upload, выходные HTML-контексты, исключения, конфигурация и секреты.

| Механизм | Что подтверждено | Ограничения/риски |
|---|---|---|
| JWT signature/expiration | parseSignedClaims + verifyWith, токен выдаётся с exp | issuer/audience не используются; отдельные ключи окружений обязательны; явный algorithm allowlist не задан |
| JWT role | полномочия берутся из текущего User в БД, не из role claim | подмена role без подписи не даёт привилегий; ключ-placeholder — H06 |
| Disabled account | filter пропускает только ACTIVE; refresh/login проверяют статус | setup обходит отключение — H03; disable не удаляет старые refresh, при re-enable они снова пригодны |
| Refresh storage | 48 SecureRandom bytes; в БД SHA-256, срок 1–60 дней валидируется | H04; JS-readable localStorage на клиенте |
| Logout | отзывает переданный refresh | выданный access остаётся пригодным до exp, другие сессии не отзываются; это ограничение реализованной модели, полного немедленного logout нет |
| Password hashing | BCrypt default strength 10; plaintext не хранится в User | H07; пользовательский setup минимум 8, initial пароль минимум 12 |
| Enumeration | неизвестный email и неверный пароль дают одинаковый текст | DISABLED/PENDING дают другой 403 до проверки пароля; unknown email обходит BCrypt и отличается по времени; disabled-login ещё отправляет Telegram notification |
| CSRF/session fixation | STATELESS, credentials передаются Bearer header/JSON, session cookie auth нет | отключение CSRF соответствует текущему способу auth; при переносе refresh в cookie защиту нужно пересмотреть |
| CORS | explicit origins, методы перечислены | headers wildcard с credentials сам по себе не доказывает exploit; origins `*` при credentials недопустимы и не валидируются startup-ом |
| SQL/command/SSRF | параметризованные Spring Data/JPQL; user SQL/command execution не найдено; Telegram host фиксирован | runtime penetration test не выполнен |
| Upload | только JPEG/PNG/WebP data URL, base64 валиден, decoded ≤5MiB, SVG отклонён | magic bytes/реальное изображение backend не проверяет; нет серверного чтения файлов по пользовательскому пути |
| XSS | большинство строк через escapeHtml, nginx CSP | M02; localStorage усиливает последствия возможного XSS |
| Admin data | admin/reports/expenses/audit защищены ADMIN matcher | отсутствие @PreAuthorize само по себе не обход, текущие endpoints защищены filter chain |
| Errors | SQL/stacktrace не отправляются generic handler-ом | неверные статусы M04, отсутствие logging L02 |

Секреты: .env, .env.server, frontend/.env присутствуют локально, Git их не отслеживает. Значения не копировались в отчёт. Шаблонный скан 14 доступных commits не нашёл Telegram tokens/private keys/GitHub tokens/AWS IDs. Произвольные пароли, API-ключи иных форматов, недоступные remote refs, старые логи и backups этим сканом не исключены. Подробности без значений: [secret-scan.json:1](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/docs/audit-2026-09-25/secret-scan.json:1>). В обоих локальных backend env установлен productionMode=false; это сведения о файлах, не о реально запущенном сервере.

Зависимости:

- BCrypt: H07 подтверждён реальным вызовом и официальным advisory.
- `npm audit`: nanoid 3.3.15 — [GHSA-28wg-ghj8-5hjv](https://github.com/advisories/GHSA-28wg-ghj8-5hjv), [GHSA-2v37-7h3g-55p8](https://github.com/advisories/GHSA-2v37-7h3g-55p8); postcss 8.5.16 — [GHSA-fxqj-rqcc-2cmp](https://github.com/advisories/GHSA-fxqj-rqcc-2cmp), [GHSA-r28c-9q8g-f849](https://github.com/advisories/GHSA-r28c-9q8g-f849). Они относятся к dev/build graph; эксплуатация через production static bundle не подтверждена. Исправлять lockfile после обновления, не менять вслепую major версии.
- Tomcat 10.1.34 входит в affected ranges нескольких опубликованных advisories. Например CVE-2025-24813 требует write-enabled DefaultServlet и иных условий для RCE; таких настроек здесь не найдено. HTTP/2 advisories нельзя считать применимыми, когда он не включён. Уязвимости multipart требуют проверки фактического пути обработки и лимитов. Источник: [Apache Tomcat security](https://tomcat.apache.org/security-10).
- Не объявлена применимой Spring CVE-2025-41242: официальный [advisory](https://spring.io/security/cve-2025-41242) исключает Tomcat с неизменёнными security defaults. Для annotation CVE-2025-41248/41249 необходимые generic method-security иерархии не найдены: [Spring notice](https://spring.io/blog/2025/09/15/spring-framework-and-spring-security-fixes-for-CVE-2025-41249-and-CVE-2025-41248/).

Полного SCA всех Maven транзитивных зависимостей и CVE сканирования Docker layers не было; безопасными их не объявляю.

# 7. Business Logic

Регистрация: Telegram → session → RegistrationService → PENDING → ADMIN decision → User PENDING_PASSWORD + hashed setup token → password setup → ACTIVE. Успешный обычный путь прослеживается; H03, M12–M15 нарушают состояния/доставку.

Продажа: UI cart → POST /api/sales + key → @Valid → role matcher → SaleService → поиск replay → lock shift → проверка OPEN/владельца → lock каждого товара → ACTIVE/остаток/лимит → snapshot unitPrice и purchasePriceAtSale → движение парфюма → скидка → payment allocation → audit → DTO. Всё в одной транзакции; ошибка поздней позиции должна откатить ранние списания. Это нужно проверять на БД, Mockito не доказывает rollback.

Обычные две продажи последнего товара используют общий lock смены и lock товара; сценарий «обе продали последний товар» через **только SaleService** не подтверждён. H02 добавляет другой writer и разрушает эту гарантию. Deadlock от обратного порядка товаров для одной смены не заявляется: lock смены сериализует такие продажи. При нескольких OPEN из старой БД возможны иные interleavings.

Скидка: отрицательная/больше 100%/выше setting отклоняются, discountAmount имеет приоритет над legacy discountPercent, total не может быть отрицательным; 100% разрешено только соответствующей настройкой. Минимальная продажная цена 1. Monetary arithmetic использует BigDecimal/HALF_UP. Floating-point UI может расходиться в округлении и не является источником финансовой истины; H09 требует согласования суммы.

Оплата: для MIXED обе части положительны и равны total; для прочих методов переданные части запрещены. Нет подтверждения эквайринга, webhook платежей, возвратов или отмены продажи. Их отсутствие — вопрос требований и операционной процедуры исправления ошибочных чеков, не выдуманный дефект интеграции.

Касса: open контролирует единственную смену, close проверяет владельца и берёт тот же lock, что sale. Повтор close → 409. Расходы не включены в ту же дисциплину блокировок — M06.

Склад: продажи и adjustments блокируют строки, отрицательный итог запрещён; операции metadata/archive не защищены — H02. Флаконы не имеют отдельного StockMovement ledger: корректировки видны лишь в audit, первоначальное изменение stock через карточку не содержит полного old/new остатка. Это ограничение прослеживаемости склада, а не доказательство пропажи записи sale.

# 8. Architecture

Разделение controller/application/persistence/domain/dto/platform/shared реализовано и проверяется семью ArchUnit rules. Контроллеры не работают с репозиториями и не возвращают JPA entities. NotificationGateway отделяет бизнес от Telegram — хорошая граница.

Основные проблемы поддерживаемости: [app.js:1](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js:1>) содержит 2329 строк, общий mutable state, страницы и обработчики; SaleService координирует около десяти зависимостей и содержит read model mapping вместе с write-сценарием. Межмодульный доступ к чужим repositories/entities делает владельца инвариантов склада/смены неочевидным. Это связано с H02/M06, а не только со стилем.

Не требуется внедрять микросервисы или отдельные domain entities ради шаблона. Практический шаг — единые команды inventory/cash, отдельные query projections, декомпозиция frontend после поведенческих тестов. Существующие module cycles не равны доказанному Spring startup cycle.

Мёртвые/устаревшие элементы: OTP-константа PHONE_CODE_TTL_MINUTES и generateVerificationCode в TelegramUpdateRouter после перехода на contact; legacy PHONE_VERIFICATION требует решения для старых sessions; adminPages используется тестом-строкой, фактический guard реализован отдельно; лишние импорты и неиспользуемые API repository — LOW cleanup. @Data/@ToString/@EqualsAndHashCode на JPA entities не найдены.

# 9. Database

Все связи представлены scalar IDs, поэтому классических lazy loading recursion/OneToMany cascade/orphanRemoval ошибок здесь нет. FK существуют для users/shifts/sales/items/expenses/tokens/stock. Физических delete endpoints для user/product/category нет; товар архивируется. Поэтому сценарий произвольного удаления товара с каскадной потерей продаж не подтверждён.

Проверены PK/NOT NULL/UNIQUE/CHECK: положительные quantities/prices, неотрицательные остатки, допустимые основные enums, допустимые поля CLOSED shift, ровно один perfume/bottle target у sale_item, cash+noncash=total, trader+idempotencyKey unique. Основные read indexes есть, но sale_items.sale_id отсутствует. Нет @Version ни в базовой сущности, ни в изменяемых агрегатах.

Email uniqueness в users case-sensitive, чтение IgnoreCase; штатные registration/seeder нормализуют lower-case, поэтому реальный duplicate-case через предоставленные writers не доказан. При импорте/прямом SQL нужен unique lower(email). Status CHECK bottles, равенство gross−discount=total и ряд межтабличных инвариантов не полностью выражены в БД; текущий сервис часть из них обеспечивает. Их отсутствие не названо SQL injection или автоматической порчей данных.

Entity length/precision часто используют JPA default, отличающийся от явной схемы; ddl-auto=validate не заменяет проверки всех размеров/check/index. Подтверждённые несовпадения — M05. Upgrade риски — M09/M21. На пустой и исторической PostgreSQL миграции **не могу подтвердить** из-за недоступного daemon.

# 10. Frontend

URL/method/body/response/enums основных форм соответствуют контроллерам; envelope success/data распаковывается. XSS escaping преимущественно есть, но M02 — конкретное исключение. Route guards — UI-ограничение, права дополнительно защищает backend.

Проверены loading/error/empty состояния и повтор submit. Центральный run показывает ошибку/toast, но не создаёт mutex. У shift есть отдельный pending, у checkout/expense/adjustment его нет; расходы и дельты также можно повторить после double-click/неопределённого ответа. Приоритет H01, затем идемпотентность остальных денежных/складских команд.

localStorage содержит оба токена, а auth user и state.token дублируют состояние. Основные дефекты — H01/H02/H09, M01/M02/M07/M17/M18, L03. Access token expiry и сеть проверены мокированными fetch; живой браузер с настоящим backend не запускался.

# 11. Backend

@Transactional используется на бизнес-границах, readOnly на чтении. Sale и close имеют согласованный pessimistic lock; successful audit участвует в той же транзакции. Self-invocation перегрузки SaleService.create не теряет транзакцию при обычном внешнем вызове, поскольку обе public entrypoints аннотированы; findPendingRequests→getRequests остаётся в outer readOnly.

Проблемы: недостаточная атомарность identity переходов, writers склада без единого concurrency контракта, внешняя сеть внутри transaction, security failures откатываются. @Async не используется; scheduled long polling есть, instance-local AtomicBoolean предотвращает overlap только в одном JVM. Несколько экземпляров long polling с одним bot token не поддержаны координацией.

Проверены null/negative/enum/ID: quantity 0/−1/>5000 отклоняется @Valid; nonexistent stock item/shift → 404; foreign sale/shift → 403; malformed JSON и null element — M04. Integer overflow в stock addition способен дать отказ вместо осмысленного max-limit; отрицательное значение проверяется, произвольное повышение остатка через такой overflow не доказано. Лучше Math.addExact/long + domain max.

# 12. API

Карта текущего API (все пути с префиксом /api):

| Область | Методы и пути | Кто / дополнительная проверка |
|---|---|---|
| Auth | POST /auth/login, /refresh, /logout, /password/setup; GET /auth/password/setup/verify | public, token/secret/credential validation в сервисах |
| Профиль | GET /auth/me | authenticated, только current user |
| Telegram | POST /telegram/registration, /telegram/webhook | public matcher; shared-secret в контроллере, если задан |
| Работники | GET /admin/workers; PATCH /{id}/status, /{id}/role | ADMIN |
| Заявки | GET /admin/registrations?status=; POST /{id}/approve, /reject | ADMIN |
| Парфюмы | GET /perfumes, /{id}, /{id}/stock-movements | ADMIN/TRADER; общий магазинный склад |
| Изменение парфюма | POST /perfumes, /{id}/stock-adjustments; PATCH /{id}, /archive, /restore | ADMIN |
| Флаконы | GET /bottles, /{id}; POST collection/stock-adjustments; PATCH /{id}/archive/restore/card | чтение ADMIN/TRADER, изменение ADMIN |
| Продажи | GET /sales, /{id}; POST /sales + Idempotency-Key | ADMIN/TRADER; TRADER только own sale/own shift |
| Смена | GET /cash-shifts/current; POST /open, /{id}/close | ADMIN/TRADER; own shift для TRADER |
| Расходы | GET/POST /expenses | ADMIN |
| Отчёты | GET /reports/daily?date=, /period?from=&to=, /cash-shifts/{id}, /low-stock | ADMIN |
| Аудит | GET /audit-log | ADMIN |
| Настройки | GET /settings/sales; PATCH /admin/settings/sales | authenticated / ADMIN |
| Health/docs | GET /health, swagger/OpenAPI вне /api | public; OpenAPI флагом отключается |

Это не multi-tenant приложение: общий склад не является ресурсом конкретного TRADER. UserId для продажи/расхода берётся из principal, не из request DTO. Адреса/корзины/wishlist endpoints отсутствуют; cart — только browser state.

Дополнительные ограничения: нет server pagination/filter/sort большинства списков; PATCH карточки фактически требует полный DTO. POST create обычно возвращает 200, а не 201 — согласовано с UI, LOW API-design. GET в собственных endpoints данные не меняет. Версионирования API нет; для текущего одного клиента это не самостоятельная ошибка.

Idempotency-Key обязателен аннотацией, но whitespace трактуется сервисом как null и выключает dedup; повтор ключа с другим payload возвращает старую продажу без проверки request fingerprint. Исправление H01 должно включить @NotBlank/строгую нормализацию и 409 при несовпадении payload. Unique constraint защищает запись, но не компенсирует новый ключ на UI.

# 13. Exceptions

ApiException → заявленный HTTP, validation → 400, DataIntegrityViolation → 409, AccessDenied → 403, AuthenticationException → 401. Details DTO не содержит SQL. MethodArgumentTypeMismatch покрывает path/query enum/date, но JSON enum идёт по другому исключению — M04.

SecurityFilterChain sendError(401/403) использует контейнерный error path и отличается от ErrorResponse @Advice; контракт стоит унифицировать и проверить интеграционно. `IllegalArgumentException.getMessage()` возвращается клиенту целиком: в просмотренных пользовательских ветках конкретного secret leak через этот handler не установлено. Catch RuntimeException в JWT фильтре и Telegram — L02/M13/M15/M20.

# 14. Performance

Главные подтверждённые источники нагрузки — M16 и синхронные уведомления под lock M13. Отчёты суммируют год данных в Java и строят большой IN(saleIds); верхний лимит периода один год есть, лимита количества строк нет. При большом числе продаж нужно SQL aggregation/batching, а не только ограничение дат.

JWT делает один поиск пользователя на каждый Bearer request, что обеспечивает актуальность role/status, но должно учитываться при capacity planning. RateLimitService сканирует всю карту под synchronized на каждый запрос. Refresh/password/session tables не имеют cleanup job — исторические строки растут. Health возвращает UP без проверки DB, поэтому не доказывает готовность бизнес-операций.

Не выполнены load test, EXPLAIN ANALYZE, slow-query/heap profiling; фактические p95/RPS и пригодность текущего размера VM **не могу подтвердить**.

# 15. Tests

Backend: 18 test classes, 97 test cases. Есть unit-тесты auth/registration/worker, cash/sales/inventory/expenses/reports, startup validators, rate limiting, image validator, principal mapper, ArchUnit. Часть негативных бизнес-проверок покрыта: чужая продажа/смена, недостаточный остаток, archived item, mixed mismatch, повторный key, последний admin последовательно.

Отсутствуют текущие полноценные MVC security tests, auth-token криптографические integration tests и end-to-end checkout. CashShiftRepositoryConcurrencyTest проверяет ожидание row lock и статус, не весь transaction sale/close/expense. Без Docker он skipped. Frontend: 4 доменных теста, 1 архитектурный, 10 source-pattern smoke tests; последние не выполняют браузерные сценарии.

Дополнительные audit-пробы используют текущие compiled classes и реальный MockMvc/Validator/BCrypt, но mocked services/repositories там, где явно указано. Frontend-пробы исполняют текущие функции в Node VM с in-memory DOM/network substitutes. Они не тестируют браузерный layout/CSP execution.

# 16. Missing Tests

Полная практическая матрица happy/negative/boundary/unauthorized/concurrency и критерии приёмки находятся в [TEST_PLAN.md:1](<C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/docs/audit-2026-09-25/TEST_PLAN.md:1>). Приоритет: H01–H05/H09; security route matrix; PostgreSQL migrations fresh+upgrade; rollback и audit persistence; image/XSS under nginx CSP; reports timezone/range; live frontend refresh/retry.

Coverage-процент не измерялся и не используется как доказательство качества. Нужны проверки наблюдаемого результата и БД, а не лишь Mockito.verify или regex исходника.

# 17. Production Risks

Релиз блокируют воспроизводимые денежные/складские и auth-дефекты H01–H05/H09, уязвимый BCrypt и непроверенный безопасный deployment H06/H08. Свежая DB и upgrade — отдельные обязательные gates: M09/M21 не выявляются unit-тестами. Локальный APP_SEED_TEST_DATA=true запрещает безопасно считать существующую БД тестовой.

Существующие .env/.env.server содержат настроенный Telegram; приложение с ними не запускалось, чтобы не менять внешнее состояние и данные. Нужна отдельная disposable PostgreSQL и отключённые outbound интеграции. Проверены инструкции backup/restore, но успешное восстановление backup **не могу подтвердить**. Нет автоматизированной проверки restore/RPO/RTO.

Server compose использует private DB network, read_only/cap_drop/no-new-privileges у приложений и healthchecks; local compose публикует PostgreSQL на всех интерфейсах с известным dev default password. Local compose нельзя использовать как production network policy. Docker image digests, non-root запуск, TLS, resource limits и внешние readiness/monitoring требуют приёмки. Не делался Docker build/run, OCI workflow не запускался.

# 18. Positive Findings

1. Реальный модульный монолит с соблюдаемыми ArchUnit границами; DTO вместо entities на HTTP.
2. ddl-auto=validate и open-in-view=false; Liquibase — источник схемы.
3. Spring Security контролирует admin endpoints; role/status читаются из БД на каждом запросе.
4. Sale/shift ownership проверки есть; прямой IDOR в просмотренных чувствительных endpoints не найден.
5. Sale/close блокируют одну запись смены, stock sale/adjustment используют pessimistic locks.
6. Сервер выбирает цену и сохраняет себестоимость на момент продажи; BigDecimal для денег.
7. Есть DB checks quantities/stocks/enums/payment allocation и FK, soft archive товаров.
8. Idempotency unique constraint и повторная проверка ключа после shift lock — правильная основа, требующая исправления UI/контракта.
9. Refresh и setup хранятся хешированными; сравнение Telegram secrets constant-time, когда secrets заданы.
10. Изображения ограничены размером/типом, SVG запрещён; nginx CSP/anti-frame/nosniff и escaping большинства полей.
11. Env исключены из Git и backend Docker context; release archive scripts используют git archive и проверяют запрещённые entries.
12. Build, unit tests и frontend production bundle воспроизводимо проходят в доступной среде.

# 19. Что не удалось проверить

- **Не могу подтвердить** startup приложения с disposable PostgreSQL, fresh/upgrade migrations, реальную блокировку/rollback всех сервисов: Docker daemon недоступен; локальные psql/initdb/pg_ctl не обнаружены в PATH.
- **Не могу подтвердить** реальное состояние production, публичные порты, TLS proxy, установленные image digests, секреты на сервере и применённые changeset. Локальные env не доказывают конфигурацию deployment.
- **Не могу подтвердить** полный browser E2E, responsive/accessibility/visual QA и исполнение XSS под фактическим CSP: UI-пробы работали в Node VM.
- **Не могу подтвердить** доставку/повтор Telegram, реальную задержку сети и поведение нескольких реплик; внешние API не вызывались.
- **Не могу подтвердить** отсутствие всех секретов во всей истории: проверены 14 доступных commits/545 blobs ограниченными regex; не сканировались недостижимые объекты, remote history, хранилища CI, logs/backups.
- **Не могу подтвердить** отсутствие остальных Maven/Docker CVE, фактические exploit preconditions для всех транзитивных библиотек. npm audit и выбранные официальные advisories проверены.
- **Не могу подтвердить** RPS/latency/heap, backup restore, disaster recovery, абсолютную полноту аудита или отсутствие иных дефектов.

Первичные sandbox-ошибки Vite/Java-проб были устранены разрешением локального чтения; финальные build/probe results успешны. Ошибка одного вызова Maven Wrapper с перенаправлением вывода также не считалась дефектом проекта: обычный `mvnw.cmd verify` прошёл. Npm 12 заблокировал esbuild postinstall по своей политике allowScripts, но platform binary установился и финальная сборка прошла.

# 20. План исправления

## ЭТАП 1 — немедленно: безопасность и целостность

1. H01: checkout operation id + pending + сохранение payload до однозначного результата; negative browser test с lost response. Дальше распространить подход на расходы/складские дельты.
2. H02/H09/M17: разделить metadata/stock/quote; версия состояния и контроль цены до commit. Критерий: продажа не восстанавливается обновлением фото, сумма совпадает с подтверждённой кассиром.
3. H03/H04: атомарный setup/refresh, session family/replay, disable revocation. Критерий: 20 конкурентных запросов дают ровно один переход.
4. H05: исправить trusted proxy и expiry rate-limit; проверить через реальный nginx.
5. H06/H07/H08/M02/M20: placeholders fail-closed, ранняя config validation, security dependencies, HTTPS, escaping и secret-free logs. Если известные значения когда-либо применялись — заменить их и отозвать соответствующие токены; факта применения аудит не установил.

## ЭТАП 2 — высокий приоритет бизнес-потоков

1. M01/M03/M04/M05: единый auth-state, persisted failure audit, правильные HTTP statuses и полные DTO bounds.
2. M06/M11/M12: сериализовать cash expenses/admin invariant/registration transitions.
3. M07/M08/M09/M21: унифицировать business date; исправить half-open intervals; новые upgrade changesets и fixtures.
4. M10/M13–M15/M18: безопасные fixtures, outbox/inbox/timeout/reissue link, валидный Telegram FSM, независимые error states отчётов.

## ЭТАП 3 — архитектура и сопровождение

1. Выделить единые inventory/cash application contracts и read projections; внешние эффекты — после commit.
2. Декомпозировать app.js по auth/cash/inventory/reports/admin при сохранении поведения тестами.
3. Определить права на себестоимость/stock history, правила возвратов, источники оплаты расходов и срок хранения audit/tokens. Сейчас эти дополнительные требования нельзя вывести однозначно.

## ЭТАП 4 — тесты и оптимизация

1. M19: обязательный CI PostgreSQL + migrations + security matrix + browser checkout; skipped DB tests не допускаются к релизу.
2. M16: pagination/media/batch queries, индекс sale_id; нагрузочный тест после функциональных исправлений.
3. L01–L03: non-root containers, диагностика, персональные totals/лимиты; clean code/настоящий lint.
4. Проверить backup restore и smoke запуска nginx/backend/database на чистом окружении, затем повторный targeted security/business audit.

# 21. Итоговая таблица

| ID | Severity | Area | Problem | File | Risk | Fix |
|---|---|---|---|---|---|---|
| H01 | HIGH | Sales/UI | Новый key на повтор checkout | app.js:1500 | Двойная продажа | Stable key + pending |
| H02 | HIGH | Inventory | Stale stock в PATCH | PerfumeService:77, BottleService:64 | Возврат списанного остатка | Отдельные DTO + version |
| H03 | HIGH | Auth | Setup активирует DISABLED | AuthService:128 | Обход отключения | State guard + atomic consume |
| H04 | HIGH | Auth | Concurrent refresh successors | AuthService:73 | Продолжение скомпрометированной сессии | Atomic rotation/family |
| H05 | HIGH | Security | XFF/cleanup обход rate limit | RequestUtils:11, RateLimitService:51 | Перебор | Trusted proxy + expiry |
| H06 | HIGH | Configuration | Known placeholders проходят prod check | AppSecurityStartupValidator:37 | Подписываемые чужие JWT при плохом config | Fail-closed bootstrap |
| H07 | HIGH | Dependencies | CVE BCrypt воспроизводится | pom.xml:12, SecurityConfig:64 | Неверное сравнение пароля | Обновить BOM |
| H08 | HIGH | Deployment | Поставляемый HTTP без TLS | nginx.conf:2 | Перехват credentials | HTTPS boundary |
| H09 | HIGH | Sales | Сумма UI отличается от commit | app.js:1786, SaleService:209 | Недостача кассы | Quote/price conflict |
| M01 | MEDIUM | Auth/UI | Refresh и state races | apiClient.js:148 | Logout/потеря работы | Single-flight/state |
| M02 | MEDIUM | Security/UI | Stored HTML в имени | app.js:1544 | HTML/XSS без CSP | Escape/textContent |
| M03 | MEDIUM | Audit | Failed auth audit откатывается | AuditLogService:33 | Нет следов атак | Отдельный security audit |
| M04 | MEDIUM | API | Client errors → 500 | GlobalExceptionHandler:76 | Ошибки/retry | MVC handlers/NotNull |
| M05 | MEDIUM | Validation | DTO превышает schema | ExpenseRequest:10, changelog:25 | Persistence errors | Size/Digits/total bounds |
| M06 | MEDIUM | Cash | Expense/close не согласованы | ExpenseService:53 | Плавающие кассовые итоги | Общий lock/явная связь |
| M07 | MEDIUM | Reports | UTC UI против business day | formatters.js:63 | Неверный день | Единая timezone |
| M08 | MEDIUM | Reports | Inclusive end | ReportService:58 | Двойная граница | >=start,<end |
| M09 | MEDIUM | Migration | Global guard silently skipped | changelog:450 | Несколько OPEN | Migration precondition |
| M10 | MEDIUM | Bootstrap | Null обязательных полей/reset fixtures | TestDataSeeder:71/231 | Startup/порча test stock | Guard/idempotent fixtures |
| M11 | MEDIUM | Identity | Last-admin race | WorkerService:102 | Нет ADMIN | Глобальный invariant lock |
| M12 | MEDIUM | Registration | Approve/reject race | RegistrationService:98 | User у отклонённой заявки | Atomic transition |
| M13 | MEDIUM | Integration | Telegram внутри transaction | TelegramBotService:76 | Блокировки/потерянная ссылка | Outbox/timeouts/reissue |
| M14 | MEDIUM | Telegram | Невалидные промежуточные данные | TelegramUpdateRouter:105 | Застревание регистрации | Общая step validation |
| M15 | MEDIUM | Telegram | Ack before success | TelegramLongPollingService:78 | Потеря/replay update | Durable inbox |
| M16 | MEDIUM | Performance | Full history/images/N+1 | SaleService:66 | Memory/latency | Pagination/batch/index |
| M17 | MEDIUM | Inventory | Stale delta/нет target=0 | app.js:2259 | Неверная инвентаризация | Серверный target/version |
| M18 | MEDIUM | Reports/UI | Ошибка заменяется иным отчётом | app.js:1086 | Неверные финансовые выводы | Error/data/range state |
| M19 | MEDIUM | QA/CI | Проверки не блокируют регрессии | frontend-smoke.test.mjs:43 | Небезопасный релиз | DB/security/browser gates |
| M20 | MEDIUM | Logging | Setup link в logs | TelegramBotService:77 | Credential leakage | Redaction |
| M21 | MEDIUM | Migration | Backfill zone != index zone | changelog:436 | Upgrade failure | Единая зона/fixtures |
| L01 | LOW | Docker | Нет explicit non-root UID | Dockerfile:18 | Увеличенный blast radius | USER + runtime test |
| L02 | LOW | Operations | Ошибки без диагностики | GlobalExceptionHandler:77 | Долгое расследование | Safe logging/request id |
| L03 | LOW | UI | Личные totals/лимит bottles | app.js:825/1331, catalog.js:41 | Неверный UI | ID-only/summary/max |

Точные абсолютные ссылки, классы, сценарии и необходимые тесты для каждой строки приведены в соответствующем описании выше.
