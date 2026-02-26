# Roadmap

## Phase 1: MVP (Недели 1-2)

### Неделя 1: Core Infrastructure
- [ ] SQLite state storage implementation
- [ ] Git repository wrapper
- [ ] Manifest parser
- [ ] Configuration management
- [ ] Базовая структура CLI

### Неделя 2: Basic Sync
- [ ] FBT file parser
- [ ] Hash computation
- [ ] Simple 2-way sync (no merge)
- [ ] Status command
- [ ] Init command
- [ ] Basic tests

**MVP Demo**: `sync-fb init` + `sync-fb status` работают

## Phase 2: Merge Engine (Недели 3-4)

### Неделя 3: 3-way Merge
- [ ] Ancestor tracking
- [ ] Semantic merge для InterfaceList
- [ ] Semantic merge для ECC
- [ ] Line-based merge для Algorithms
- [ ] Conflict detection

### Неделя 4: Resolution
- [ ] Interactive resolve command
- [ ] Auto-resolve rules
- [ ] Backup before merge
- [ ] Reset command
- [ ] Merge tests

**Phase 2 Demo**: Полный цикл update → resolve при конфликтах

## Phase 3: Production (Недели 5-8)

### Неделя 5: Docker
- [ ] Dockerfile
- [ ] docker-compose.yml
- [ ] Volume handling
- [ ] Git credentials via env
- [ ] CI/CD pipeline

### Неделя 6: Polish
- [ ] Config command
- [ ] Backup command
- [ ] Logging
- [ ] Error handling
- [ ] Documentation

### Неделя 7: Testing
- [ ] Unit tests (80%+ coverage)
- [ ] Integration tests
- [ ] Docker tests
- [ ] Performance tests

### Неделя 8: Release
- [ ] Release 1.0.0
- [ ] Installation scripts
- [ ] User documentation
- [ ] Migration guide

## Текущий статус

**Готово:**
- [x] Проектная структура Maven
- [x] Базовые модели данных
- [x] CLI заглушки
- [x] Документация

**В процессе:**
- [ ] Реализация сервисов
- [ ] SQLite storage
- [ ] Git integration

**Следующий шаг:** Реализация StateStorageImpl и LibraryRepositoryImpl