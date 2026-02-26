# Docker интеграция

## Требования

- Docker с поддержкой volumes
- Git внутри контейнера
- Персистентный volume для кэша (критично!)

## Dockerfile

```dockerfile
FROM eclipse-temurin:17-jre-alpine

WORKDIR /opt/sync-fb

# Install git
RUN apk add --no-cache git

# Copy application
COPY target/fb-sync-*.jar app.jar

# Create cache directory
RUN mkdir -p /opt/sync-fb/cache

# Volume for state persistence
VOLUME ["/opt/sync-fb/cache"]

ENTRYPOINT ["java", "-jar", "app.jar"]
```

## docker-compose.yml

```yaml
version: '3.8'

services:
  fb-sync:
    image: fb-sync:latest
    volumes:
      - fb-sync-cache:/opt/sync-fb/cache
      - ./workspace:/workspace
    working_dir: /workspace
    command: ["status"]

volumes:
  fb-sync-cache:
```

## Kubernetes

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: fb-sync
spec:
  template:
    spec:
      containers:
      - name: fb-sync
        image: fb-sync:latest
        volumeMounts:
        - name: cache
          mountPath: /opt/sync-fb/cache
        - name: workspace
          mountPath: /workspace
      volumes:
      - name: cache
        persistentVolumeClaim:
          claimName: fb-sync-cache
      - name: workspace
        emptyDir: {}
```

## Типичные проблемы

### Проблема: Потеря state.db при перезапуске
**Причина**: Volume не настроен или используется emptyDir без PVC
**Решение**: Обязательный persistent volume для кэша

### Проблема: Git authentication
**Решение**: 
- Git credentials через secrets
- SSH keys через secrets
- Personal access tokens

### Проблема: Permission denied
**Решение**: 
```dockerfile
RUN addgroup -g 1000 fbsync && \
    adduser -u 1000 -G fbsync -s /bin/sh -D fbsync
USER fbsync
```

## Безопасность

- Не храните credentials в образе
- Используйте Docker secrets или K8s secrets
- Ограничьте сетевой доступ контейнера
- Регулярно обновляйте базовый образ