# Безопасная сборка release-архива

Release-архив нельзя создавать обычным архивированием всей папки проекта. Такой способ захватывает локальные `.env`, Git-историю, IDE-файлы, зависимости и результаты сборки.

## Что входит в release

Скрипты используют `git archive HEAD`, поэтому в архив попадают только файлы последнего коммита. Локальные ignored-файлы не включаются.

Разрешены конфигурационные шаблоны:

- `.env.example`;
- `.env.server.example`;
- `frontend/.env.example`.

Запрещены:

- `.env` и любые реальные environment-файлы;
- `.git`, `.idea`, `.vscode`;
- `target`, `node_modules`, `dist`, `.vite`;
- логи, patch-файлы и уже созданные release-архивы.

## Windows PowerShell

Из корня репозитория:

```powershell
.\scripts\create-release-archive.ps1
```

Архив будет создан в:

```text
outputs/bay-parfume-release.zip
```

## Linux/macOS/Git Bash

```bash
./scripts/create-release-archive.sh
```

## Автоматический тест скриптов

```bash
./scripts/tests/release-archive-test.sh
```

Тест создаёт временный чистый Git-репозиторий, проверяет успешный release, отклонение архива с `.env` и отказ при грязном working tree.

## Проверка существующего архива

Windows:

```powershell
.\scripts\verify-release-archive.ps1 -ArchivePath .\outputs\bay-parfume-release.zip
```

Linux/macOS/Git Bash:

```bash
./scripts/verify-release-archive.sh ./outputs/bay-parfume-release.zip
```

## Почему скрипт требует чистый Git working tree

`git archive HEAD` собирает воспроизводимый набор файлов конкретного коммита. Если есть незакоммиченные изменения, release не соответствует проверенному commit SHA. Поэтому скрипт завершится ошибкой, пока изменения не будут закоммичены или временно убраны через `git stash`.

## Что делать после случайной передачи `.env`

Удаления файла из следующего архива недостаточно. Все находившиеся в переданном `.env` credentials необходимо считать раскрытыми:

1. отозвать и заменить Telegram Bot token;
2. заменить JWT secret и завершить действующие сессии;
3. заменить Telegram webhook/registration secrets;
4. сменить пароль PostgreSQL;
5. сменить пароли seeded ADMIN/TRADER;
6. проверить серверные и Telegram-логи на неизвестные обращения.

Значения секретов не должны помещаться в issue, MR, commit message, документацию или чат.
