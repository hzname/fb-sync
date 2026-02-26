# Спецификация CLI sync-fb

## Команды

### init
```
sync-fb init <library-url> [options]

Options:
  -d, --directory PATH    Рабочая директория (default: текущая)
  -c, --cache PATH        Директория кэша (default: .sync-fb)
  --git-username USER     Имя пользователя Git
  --git-password PASS     Пароль/токен Git
```

Инициализация sync-fb в рабочей директории.

### status
```
sync-fb status [options]

Options:
  --json                  Вывод в формате JSON
  -f, --filter STATUS     Фильтр по статусу (synced, modified, conflict, etc.)
```

Показывает статус синхронизации всех FB.

### update
```
sync-fb update [options]

Options:
  -n, --dry-run           Показать изменения без применения
  -a, --auto-resolve      Авторазрешение простых конфликтов
  --force                 Принудительное обновление (сброс локальных изменений)
  FB_NAME                 Обновить только указанный FB
```

Обновление FB из центральной библиотеки.

### resolve
```
sync-fb resolve [FB_NAME] [options]

Options:
  --take-local            Использовать локальную версию
  --take-incoming         Использовать версию из библиотеки
```

Интерактивное разрешение конфликтов.

### reset
```
sync-fb reset [--all | FB_NAME]
```

Сброс FB к версии библиотеки (дискард локальных изменений).

### backup
```
sync-fb backup [options]

Options:
  -o, --output PATH       Путь для сохранения бэкапа
```

Создание бэкапа локальных изменений.

### config
```
sync-fb config [options]

Options:
  -l, --list              Показать все настройки
  -s, --set KEY=VALUE     Установить значение
```

Управление конфигурацией.

## Коды возврата

| Код | Описание |
|-----|----------|
| 0 | Успех |
| 1 | Общая ошибка |
| 2 | Ошибка инициализации |
| 3 | Конфликты требуют разрешения |
| 4 | Сеть недоступна |
| 5 | Git ошибка |

## Примеры использования

```bash
# Инициализация
sync-fb init https://github.com/company/fb-library.git

# Проверка статуса
sync-fb status

# Обновление с автоматическим разрешением
sync-fb update --auto-resolve

# Разрешение конфликтов
sync-fb resolve MyFunctionBlock

# Бэкап
sync-fb backup --output /backups/fb-$(date +%Y%m%d).zip
```