# Модели данных

## SQLite Schema

```sql
-- Конфигурация
CREATE TABLE config (
    key TEXT PRIMARY KEY,
    value TEXT NOT NULL
);

-- Сохранённые ancestor-версии
CREATE TABLE ancestors (
    fb_name TEXT PRIMARY KEY,
    version TEXT NOT NULL,
    hash TEXT NOT NULL,
    content_hash TEXT,
    stored_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Неразрешённые конфликты
CREATE TABLE conflicts (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    fb_name TEXT NOT NULL,
    conflict_type TEXT NOT NULL,
    element_path TEXT NOT NULL,
    local_value TEXT,
    incoming_value TEXT,
    base_value TEXT,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(fb_name, element_path)
);

-- История синхронизации
CREATE TABLE sync_history (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    fb_name TEXT NOT NULL,
    operation TEXT NOT NULL,
    from_version TEXT,
    to_version TEXT,
    result TEXT NOT NULL,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Индексы
CREATE INDEX idx_ancestors_name ON ancestors(fb_name);
CREATE INDEX idx_conflicts_fb ON conflicts(fb_name);
CREATE INDEX idx_history_fb ON sync_history(fb_name);
```

## Manifest Format (manifest.json)

```json
{
  "name": "company-fb-library",
  "version": "2.3.1",
  "created_at": "2024-01-15T10:30:00Z",
  "function_blocks": {
    "MotorControl": {
      "name": "MotorControl",
      "version": "1.2.0",
      "hash": "sha256:abc123...",
      "file_path": "types/MotorControl.fbt",
      "dependencies": {
        "Standard": "^1.0.0"
      }
    }
  },
  "metadata": {
    "description": "Standard function blocks for motor control"
  }
}
```

## FBT File Format

```xml
<?xml version="1.0" encoding="UTF-8"?>
<FBType Name="MotorControl" Version="1.2.0"
        Comment="Motor control function block">
  
  <Identification Standard="61499-2" Description="Motor control"/>
  
  <VersionInfo Version="1.2.0" Author="John Doe" Date="2024-01-15"/>
  
  <InterfaceList>
    <EventInputs>
      <Event Name="START" Type="Event" Comment="Start motor"/>
      <Event Name="STOP" Type="Event" Comment="Stop motor"/>
    </EventInputs>
    <EventOutputs>
      <Event Name="RUNNING" Type="Event" Comment="Motor is running"/>
    </EventOutputs>
    <InputVars>
      <VarDeclaration Name="Speed" Type="REAL" Comment="Target speed"/>
    </InputVars>
  </InterfaceList>
  
  <BasicFB>
    <ECC>
      <ECState Name="STOPPED" x="100" y="100"/>
      <ECState Name="RUNNING" x="300" y="100"/>
      <ECTransition Source="STOPPED" Destination="RUNNING" 
                   Condition="START"/>
    </ECC>
    
    <Algorithm Name="START_ALG" Comment="Start algorithm"
               Type="ST">
      <ST Text="SpeedOut := Speed;"/>
    </Algorithm>
  </BasicFB>
</FBType>
```