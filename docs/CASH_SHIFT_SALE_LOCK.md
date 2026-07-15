# Синхронизация продажи и закрытия кассовой смены

## Проблема

Ранее `SaleService.create(...)` читал кассовую смену обычным `findById(...)`,
а `CashShiftService.close(...)` использовал `findByIdForUpdate(...)`. Из-за этого
продажа могла проверить статус `OPEN`, после чего параллельная транзакция
закрывала смену, а продажа всё равно завершалась.

## Реализация

Обе операции теперь сначала вызывают:

```java
cashShiftRepository.findByIdForUpdate(shiftId)
```

Метод репозитория имеет `@Lock(LockModeType.PESSIMISTIC_WRITE)`. Блокировка
удерживается до завершения транзакции.

Поведение при гонке:

1. Если продажа получает lock первой, закрытие ждёт завершения продажи, затем
   формирует отчёт уже с учётом этой продажи.
2. Если закрытие получает lock первым, продажа ждёт commit закрытия, повторно
   читает строку со статусом `CLOSED` и получает HTTP 409.

## Автоматические проверки

- `SaleServiceTest#create_usesPessimisticShiftLockToSerializeWithClose` проверяет,
  что сервис продажи использует locking-метод и не вызывает обычный `findById`.
- `CashShiftRepositoryLockContractTest` проверяет наличие
  `PESSIMISTIC_WRITE` на repository-методе.
- `CashShiftRepositoryConcurrencyTest` поднимает PostgreSQL 16 через
  Testcontainers, запускает две реальные транзакции и проверяет, что вторая
  locking-операция ждёт commit первой, а затем видит статус `CLOSED`.

Concurrency-test автоматически пропускается, если Docker недоступен. В CI и
перед production-приёмкой Docker должен быть доступен, и пропуск этого теста
не считается достаточным подтверждением.
