# Итерация 2 — HIGH Security

Дата: 25 сентября 2026. Изменения внесены в рабочее дерево, без commit и deployment.
Область: H03–H08 из аудита; связанная часть M01 нужна для безопасной ротации на frontend.

## Исправлено

| ID | Код до изменения | Изменение | Проверка и ограничения |
|---|---|---|---|
| H03 | Setup безусловно активировал пользователя; использованный токен сохранялся без атомарной проверки | Только PENDING_PASSWORD; блокировка пользователя, условный UPDATE used_at с проверкой срока; disable удаляет setup/refresh tokens. Смена роли также берёт user lock, чтобы не перезаписать устаревший статус | Unit-тесты ACTIVE/DISABLED/consume=0 и disable. PostgreSQL consume/rollback тесты добавлены, но пропущены |
| H04 | Два refresh могли создать разных преемников, replay не отзывал сессию | User lock для login/refresh/logout/status; семейство UUID; чтение token после lock; replay отзывает family с commit при 401; logout отзывает family | Unit-тесты преемника/replay; PostgreSQL 20 concurrent refresh + committed revocation добавлен, но пропущен |
| H04 / часть M01 | Одновременные 401 независимо обновляли refresh, поздний ответ мог восстановить logout | Общий promise refresh, Web Locks между вкладками при доступности API, защита смены локальной сессии, сохранение credentials при 503/network failure | 5 новых исполняемых frontend-тестов; полноценный browser E2E не выполнялся |
| H05 | Прямое доверие XFF/X-Real-IP; Telegram очищал login по короткому TTL | IP берётся из servlet request; native Tomcat доверяет только явному proxy regex; nginx заменяет XFF. У каждого окна expiresAt; независимые квоты IP/аккаунта | Тесты подмены заголовков, окна 3/15 минут и смены IP/email. Полная proxy-chain проверка на nginx не выполнена |
| H06 | Шаблон JWT/паролей проходил validation; seeders выполнялись раньше | Проверки перед seeders; запрет опубликованных placeholders; отсутствие bootstrap credentials допустимо при существующем ACTIVE ADMIN | Тесты placeholders, порядка runners, первичного и повторного запуска |
| H07 | Boot 3.4.2 / Security 6.4.2, нет ограничения UTF-8 | Boot 3.5.16 / Security 6.5.11; строгий PasswordEncoder, DTO и service guard до 72 байт; Unicode boundary tests | Первый новый тест выявил совместимое усечение в raw BCrypt.matches даже после BOM update. Добавлен строгий encoder приложения; итоговый regression проходит. Существующие хеши допустимых паролей совместимы |
| H08 | Production compose отдавал интерфейс и API по HTTP | Отдельный nginx.server.conf: TLS 1.2/1.3, redirect, HSTS; обязательный cert directory, HTTPS origins validation, точный trusted proxy IP | Compose config --quiet и unit-валидатор прошли. Сертификат, nginx startup и внешний HTTPS не проверены |

## Результат тестов

Промежуточные полные backend suites:
- После H03: 102 cases, 99 passed, 3 skipped.
- После H04: 104 cases, 100 passed, 4 skipped; frontend 20/20.
- После H05: 107 cases, 103 passed, 4 skipped.
- После H06: 114 cases, 110 passed, 4 skipped.
- Первый прогон H07: 116 cases, 1 failure (raw BCrypt.matches), 4 skipped. Ошибка не скрыта: ограничение перенесено также в production encoder.

Итог:
- Maven 3.9.16 `verify`: BUILD SUCCESS; 122 cases, **118 passed, 4 skipped**, failures/errors 0; JAR собран.
- Node `--test tests/*.test.mjs`: **20/20 passed**.
- Vite production build: PASS.
- `docker compose --env-file .env.server.example -f docker-compose.server.yml config --quiet`: PASS, контейнеры не запускались.
- `git diff --check`: PASS.

Maven Wrapper не запустился в текущем окружении; использован установленный Maven 3.9.16 из wrapper cache. Maven dependency download и Vite потребовали разрешённого запуска вне sandbox. Docker API недоступен. Никакая рабочая БД и внешние Telegram API не использовались.

## Добавленные тесты

25 backend test cases (включая 3 новых PostgreSQL cases), 5 frontend tests. Обновлены существующие AuthServiceTest, WorkerServiceTest и smoke assertions под новый контракт без ослабления проверок.

Новые классы: PasswordSetupConcurrencyTest (20 consumers и rollback), RefreshRotationConcurrencyTest (20 refresh, ровно один успех и commit отзыва family), InitialAdminSeederTest, PasswordSecurityTest, ProductionTransportValidatorTest, RequestUtilsTest. Дополнены тесты rate-limit и startup validation.

## Оставшиеся проблемы

- Приёмка H03/H04 не завершена на реальном PostgreSQL: все 3 новых DB cases skipped. Также skipped прежний CashShiftRepositoryConcurrencyTest. Нужны fresh/upgrade migration tests, service-level setup/disable гонки и rollback на disposable PostgreSQL.
- H08 подготовлен в репозитории, но не закрыт на deployed окружении: нужны доверенный сертификат/домен, nginx -t, HTTP redirect, HTTPS handshake и проверка proxy/rate-limit снаружи.
- Новая миграция 018 отзывает все существующие refresh tokens. Пользователям потребуется повторный вход. Уже выданные access JWT действуют до expiry, если пользователь не отключён.
- Старые пароли свыше 72 UTF-8 bytes теперь отклоняются. Для таких аккаунтов нужна административная процедура восстановления; автоматический сброс не выполнялся.
- Web Locks доступны не во всех браузерах. Без них single-flight действует в одной вкладке; при межвкладочной гонке backend отказывает и отзывает family. Полный M01 (app state / multi-tab lifecycle) не объявляется закрытым.
- Rate limiter хранится в памяти одного экземпляра, без общего store для нескольких реплик. Cleanup остаётся линейным; это отдельная performance-задача.
- Не исправлены HIGH business H01, H02, H09. Не исправлены остальные MEDIUM/LOW, в том числе M02 HTML escaping и M20 logging setup links. Косметический рефакторинг не выполнялся.
- Полный аудит всех транзитивных CVE и OCI images не выполнялся.

## Следующий этап

Итерация 3 — Business Logic: H01 (устойчивая попытка checkout), H02 (metadata отдельно от stock), H09 (контроль подтверждённой цены). DB/HTTPS gates выше остаются обязательными до релиза.

## Источники для H07

- https://spring.io/security/cve-2025-22228/
- https://spring.io/security/cve-2025-22234/
- https://docs.spring.io/spring-boot/3.5/appendix/dependency-versions/coordinates.html
- https://github.com/spring-projects/spring-security/blob/main/crypto/src/main/java/org/springframework/security/crypto/bcrypt/BCrypt.java

## Изменённые и добавленные файлы

- [.env.server.example](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/.env.server.example)
- [DEPLOY_TEMP_SERVER.md](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/DEPLOY_TEMP_SERVER.md)
- [TLS_SETUP.md](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/TLS_SETUP.md)
- [docker-compose.server.yml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/docker-compose.server.yml)
- [frontend/nginx.conf](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/nginx.conf)
- [frontend/nginx.server.conf](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/nginx.server.conf)
- [frontend/src/api/apiClient.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/api/apiClient.js)
- [frontend/src/app/app.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js)
- [frontend/tests/auth-refresh.test.mjs](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/tests/auth-refresh.test.mjs)
- [frontend/tests/frontend-smoke.test.mjs](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/tests/frontend-smoke.test.mjs)
- [pom.xml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/pom.xml)
- [src/main/java/kz/bay/parfume/bootstrap/InitialAdminSeeder.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/bootstrap/InitialAdminSeeder.java)
- [src/main/java/kz/bay/parfume/integration/telegram/config/TelegramSecurityStartupValidator.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/config/TelegramSecurityStartupValidator.java)
- [src/main/java/kz/bay/parfume/modules/identity/application/AuthService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/AuthService.java)
- [src/main/java/kz/bay/parfume/modules/identity/application/WorkerService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/WorkerService.java)
- [src/main/java/kz/bay/parfume/modules/identity/domain/RefreshToken.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/domain/RefreshToken.java)
- [src/main/java/kz/bay/parfume/modules/identity/dto/LoginRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/dto/LoginRequest.java)
- [src/main/java/kz/bay/parfume/modules/identity/dto/PasswordSetupRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/dto/PasswordSetupRequest.java)
- [src/main/java/kz/bay/parfume/modules/identity/persistence/PasswordSetupTokenRepository.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/persistence/PasswordSetupTokenRepository.java)
- [src/main/java/kz/bay/parfume/modules/identity/persistence/RefreshTokenRepository.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/persistence/RefreshTokenRepository.java)
- [src/main/java/kz/bay/parfume/modules/identity/persistence/UserRepository.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/persistence/UserRepository.java)
- [src/main/java/kz/bay/parfume/platform/config/AppSecurityStartupValidator.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/config/AppSecurityStartupValidator.java)
- [src/main/java/kz/bay/parfume/platform/config/ProductionTransportValidator.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/config/ProductionTransportValidator.java)
- [src/main/java/kz/bay/parfume/platform/config/SecurityConfig.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/config/SecurityConfig.java)
- [src/main/java/kz/bay/parfume/platform/security/RateLimitService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/security/RateLimitService.java)
- [src/main/java/kz/bay/parfume/platform/security/StrictBcryptPasswordEncoder.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/security/StrictBcryptPasswordEncoder.java)
- [src/main/java/kz/bay/parfume/platform/web/RequestUtils.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/web/RequestUtils.java)
- [src/main/java/kz/bay/parfume/shared/security/PasswordPolicy.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/shared/security/PasswordPolicy.java)
- [src/main/resources/application.yml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/application.yml)
- [src/main/resources/db/changelog/018-refresh-families.yaml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/018-refresh-families.yaml)
- [src/main/resources/db/changelog/db.changelog-master.yaml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/db.changelog-master.yaml)
- [src/test/java/kz/bay/parfume/bootstrap/InitialAdminSeederTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/bootstrap/InitialAdminSeederTest.java)
- [src/test/java/kz/bay/parfume/modules/identity/application/AuthServiceTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/modules/identity/application/AuthServiceTest.java)
- [src/test/java/kz/bay/parfume/modules/identity/application/WorkerServiceTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/modules/identity/application/WorkerServiceTest.java)
- [src/test/java/kz/bay/parfume/modules/identity/persistence/PasswordSetupConcurrencyTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/modules/identity/persistence/PasswordSetupConcurrencyTest.java)
- [src/test/java/kz/bay/parfume/modules/identity/persistence/RefreshRotationConcurrencyTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/modules/identity/persistence/RefreshRotationConcurrencyTest.java)
- [src/test/java/kz/bay/parfume/platform/config/AppSecurityStartupValidatorTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/platform/config/AppSecurityStartupValidatorTest.java)
- [src/test/java/kz/bay/parfume/platform/config/ProductionTransportValidatorTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/platform/config/ProductionTransportValidatorTest.java)
- [src/test/java/kz/bay/parfume/platform/security/PasswordSecurityTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/platform/security/PasswordSecurityTest.java)
- [src/test/java/kz/bay/parfume/platform/security/RateLimitServiceTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/platform/security/RateLimitServiceTest.java)
- [src/test/java/kz/bay/parfume/platform/web/RequestUtilsTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/platform/web/RequestUtilsTest.java)
