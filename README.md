# fb-sync

Java CLI-инструмент для синхронизации функциональных блоков IEC 61499 между центральной библиотекой и пользовательскими рабочими пространствами 4diac IDE.

## Описание

`fb-sync` обеспечивает:
- Синхронизацию типовой библиотеки FB из центрального Git-репозитория
- Отслеживание локальных модификаций пользователем
- Семантический 3-way merge при конфликтах
- Работу в Docker-контейнерах без shared storage

## Быстрый старт

```bash
# Инициализация
sync-fb init --library-url https://github.com/company/fb-library.git

# Проверка статуса
sync-fb status

# Обновление из библиотеки
sync-fb update

# Разрешение конфликтов
sync-fb resolve
```

## Архитектура

См. [документацию](docs/ARCHITECTURE.md)

## Сборка

```bash
mvn clean package
```

## Docker

```bash
docker build -t fb-sync .
docker run -v fb-sync-cache:/opt/sync-fb/cache fb-sync update
```

## Лицензия

MIT