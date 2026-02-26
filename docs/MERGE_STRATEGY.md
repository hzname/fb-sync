# Стратегия 3-way Merge

## Проблема

Пользователи могут изменять типовые FB локально. При обновлении библиотеки нужно:
1. Определить, что изменилось в библиотеке
2. Определить, что изменил пользователь
3. Разрешить конфликты при необходимости

## Решение: Semantic 3-way Merge

```
         Base (ancestor)
         /            \
    Local           Incoming
    (user)         (library)
         \            /
         \          /
          \        /
        Merged Result
```

## Элементы FB и стратегии merge

### 1. InterfaceList (входы/выходы/события)

| Сценарий | Стратегия |
|----------|-----------|
| Library добавляет | AUTO: добавляем |
| Library удаляет (не используется локально) | AUTO: удаляем |
| Library удаляет (используется локально) | CONFLICT |
| Local добавляет | KEEP: сохраняем локальное |
| Both добавляют разное | AUTO: объединяем |

### 2. ECC (State Machine)

| Элемент | Стратегия |
|---------|-----------|
| States (координаты) | KEEP local (UI layout) |
| States (логика) | CONFLICT если изменили оба |
| Transitions | CAUTIOUS: проверка валидности |
| Algorithms | Line-based diff |

### 3. Algorithm Body (ST/Java код)

Используем построчный diff с conflict markers:
```
<<<<<<< LOCAL
  local code
=======
  incoming code
>>>>>>> INCOMING
```

## Авторазрешение

Правила для автоматического merge без конфликтов:

1. **Non-overlapping changes**: local и incoming изменили разные части
2. **Same change**: local и incoming сделали одинаковое изменение
3. **Safe additions**: добавление новых элементов в разные места
4. **Coordinate changes**: позиционные изменения (всегда берём local)

## Конфликты требующие ручного разрешения

1. Both modified same algorithm line
2. Library deleted element used locally
3. Both modified ECC transition logic
4. Structural changes in interface

## Формат сохранения конфликтов

```json
{
  "fbName": "MyFB",
  "type": "ALGORITHM_CHANGED",
  "elementPath": "Alg1/Body/Line23",
  "localValue": "x := x + 1;",
  "incomingValue": "x := x * 2;",
  "baseValue": "x := x;",
  "description": "Algorithm body modified in both versions"
}
```