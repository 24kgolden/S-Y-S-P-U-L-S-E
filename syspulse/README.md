# ◈ SysPulse

**Monitor de sistema avanzado para Linux** — Estilo cyberpunk, tiempo real, construido con Java 21.

```
╭─────────────────────────────────────────────────────────────────────────────────╮
│                              ◈ SysPulse ◈                                      │
│  hostname  Ubuntu 24.04.1 LTS  up: 3d 14h 22m       kernel: 6.8.0  java: 21  │
├─────────────────────────────────────────────────────────────────────────────────┤
╭─ CPU ──────────────────────────────╮╭─ MEM ────────────────────────────────────╮
│ Total ██████████░░░░░░░░░░  52.3% ││ RAM   ███████████████░░░░░  74.1%       │
│ Freq  3.60 GHz  (4/8 cores)       ││ Used  11.8 GB / 16.0 GB                 │
│ Load  1.24  0.87  0.72  (1/5/15m) ││ Free  4.2 GB                            │
│ Cores:                             ││ Swap  ████░░░░░░░░░░░░░░░░  18.3%       │
│ C0  ████████░░  72.1%  C1 ██░░  21%││      2.9 GB / 16.0 GB                  │
│ C2  ██████░░░░  58.4%  C3 ░░░░   4%│╰─────────────────────────────────────────╯
╰────────────────────────────────────╯
╭─ DISK ─────────────╮╭─ NET ──────────────────────────────────────────────────╮
│ /        ████  42% ││ CPU Temp  63°C                                         │
│ 210GB / 500GB ext4 ││ eth0     192.168.1.42                                  │
│ /home    ██░░  21% ││          ▲ 1.2 MB/s     ▼ 4.8 MB/s                    │
│ 420GB / 2.0TB ext4 ││ wlan0    10.0.0.15                                     │
╰────────────────────╯│          ▲ 0.1 KB/s     ▼ 12.3 KB/s                   │
                      ╰────────────────────────────────────────────────────────╯
╭─ PROCESSES ─────────────────────────────────────────────────────────────────────╮
│ PID      NAME                   USER        CPU%      MEM      ST              │
│ ────────────────────────────────────────────────────────────────────────────── │
│ 3421     firefox                mclovin    22.4%    512.0 MB   S               │
│ 1847     java                   mclovin     8.1%    256.3 MB   R               │
│ 2903     code                   mclovin     4.2%    312.0 MB   S               │
│ 891      Xorg                   root        2.1%     64.0 MB   S               │
╰─────────────────────────────────────────────────────────────────────────────────╯
  q:Salir  s:SortBy  r:Refresh  h:Help
```

---

## 📋 Descripción

SysPulse es un **monitor de sistema CLI** moderno para Linux, inspirado en `btop`, `htop` y `glances`. Muestra en tiempo real:

- **CPU**: uso total, por núcleo, frecuencia, load average
- **Memoria**: RAM usada/libre, swap, page cache
- **Disco**: particiones montadas con uso y espacio
- **Red**: velocidad de upload/download por interfaz
- **Temperatura**: sensor CPU (requiere hardware compatible)
- **Procesos**: top N procesos ordenados por CPU/RAM/PID

---

## 🏗️ Arquitectura

```
com.syspulse/
│
├── app/
│   └── SysPulseApp.java          # Entry point + loop principal
│
├── config/
│   └── AppConfig.java            # Configuración centralizada (Singleton)
│
├── model/
│   └── SystemSnapshot.java       # DTOs de métricas (Value Objects)
│
├── services/
│   ├── MetricsCollector.java     # Interfaz base (Strategy pattern)
│   ├── OshiProvider.java         # Singleton OSHI (evita reinicialización)
│   ├── DataCollectorService.java # Orquestador + scheduler
│   └── SystemInfoCollector.java  # Info estática del OS
│
├── cpu/
│   └── CpuCollector.java         # Métricas CPU con delta de ticks
│
├── memory/
│   └── MemoryCollector.java      # RAM y swap via OSHI GlobalMemory
│
├── disk/
│   └── DiskCollector.java        # Particiones via OSFileStore
│
├── network/
│   └── NetworkCollector.java     # Interfaces con velocidad delta
│
├── process/
│   └── ProcessCollector.java     # Top procesos con CPU% real
│
├── temperature/
│   └── TemperatureCollector.java # Sensores hwmon/thermal
│
├── ui/
│   ├── UiRenderer.java           # Motor TUI Lanterna (doble buffer)
│   └── ColorTheme.java           # Paleta de colores cyberpunk
│
└── utils/
    ├── FormatUtils.java          # Formateo de bytes/tiempo/%
    └── BarRenderer.java          # Barras de progreso Unicode
```

### Patrones de diseño usados

| Patrón | Dónde | Por qué |
|--------|-------|---------|
| **Singleton** | `AppConfig`, `OshiProvider` | Una sola instancia costosa compartida |
| **Strategy** | `MetricsCollector<T>` | Collectors intercambiables |
| **Facade** | `DataCollectorService` | Oculta complejidad de orchestración |
| **Observer** | `addSnapshotListener()` | UI reactiva a nuevos datos |
| **Value Object** | `SystemSnapshot` | Inmutabilidad, thread-safety |
| **Builder** | Todos los `@Builder` de Lombok | Construcción legible |

### Flujo de datos

```
┌─────────────────────────────────────────────────┐
│              DataCollectorService                │
│   ScheduledExecutor (cada 1000ms)               │
│                                                  │
│  CpuCollector ──────┐                           │
│  MemoryCollector ───┤                           │
│  DiskCollector ─────┼──► SystemSnapshot ──────► │──► UiRenderer.render()
│  NetworkCollector ──┤   (AtomicReference)       │    (hilo del scheduler)
│  ProcessCollector ──┤                           │
│  TempCollector ─────┘                           │
└─────────────────────────────────────────────────┘
         ▲
         │ pollInput() 60fps
    Hilo Principal (Input Loop)
         │ 'q' → running=false
         ▼
       shutdown()
```

---

## 🔧 Tecnologías

| Librería | Versión | Propósito |
|----------|---------|-----------|
| **OSHI** | 6.6.1 | Hardware/OS info (CPU, RAM, disco, red, sensores) |
| **Lanterna** | 3.1.2 | TUI framework (panels, colores, keyboard) |
| **JLine** | 3.26.3 | Utilidades de terminal avanzadas |
| **SLF4J + Logback** | 2.0 / 1.5 | Logging a archivo (no stdout en modo TUI) |
| **Jackson** | 2.17 | Serialización JSON para exportación de métricas |
| **Lombok** | 1.18 | Reducción de boilerplate (@Builder, @Data) |

### ¿Por qué OSHI?
- Acceso multiplataforma a hardware sin JNI manual
- API limpia y bien documentada
- Lee `/proc`, `/sys`, `hwmon` en Linux automáticamente
- Soporta cálculo de deltas de CPU (exacto como `top`)

### ¿Por qué Lanterna?
- El mejor TUI framework para Java actualmente mantenido
- Doble buffer nativo (sin flickering)
- Manejo de resize de terminal
- Soporte de colores RGB en terminales modernas
- Alternativa a ncurses pero en Java puro

---

## 🚀 Instalación y uso

### Requisitos
- Java 21+
- Linux (Ubuntu, Fedora, Arch, Debian, etc.)
- Terminal con soporte de colores (xterm-256color recomendado)
- Maven 3.8+

### Compilar
```bash
git clone https://github.com/usuario/syspulse.git
cd syspulse
mvn clean package
```

El JAR ejecutable se genera en `target/syspulse-1.0.0.jar`.

### Ejecutar
```bash
# Ejecución normal
java -jar target/syspulse-1.0.0.jar

# Con colores forzados (algunos terminales)
TERM=xterm-256color java -jar target/syspulse-1.0.0.jar

# Más memoria si hay muchos procesos
java -Xmx128m -jar target/syspulse-1.0.0.jar
```

### Atajos de teclado

| Tecla | Acción |
|-------|--------|
| `q` | Salir |
| `s` | Cambiar ordenamiento de procesos (CPU → MEM → PID → NAME) |
| `r` | Forzar refresco inmediato |
| `h` | Mostrar ayuda |

---

## ⚙️ Configuración

SysPulse busca configuración en `~/.syspulse/config.properties`.

```properties
# Intervalo de actualización (milisegundos)
refresh.interval.ms=1000

# Máximo de procesos visibles
processes.max.displayed=10

# Ordenar por: CPU, MEMORY, PID, NAME
processes.sort.by=CPU

# Tema: CYBERPUNK, MATRIX, CLASSIC, MINIMAL
ui.color.theme=CYBERPUNK

# Mostrar uso por núcleo
cpu.show.per.core=true

# Umbrales de alerta
threshold.cpu.critical=90.0
threshold.ram.warning=75.0
threshold.ram.critical=90.0
threshold.disk.warning=80.0
threshold.temp.critical=85.0
```

Los logs se guardan en `~/.syspulse/logs/syspulse.log`.

---

## 🗺️ Roadmap

### v1.1 — Historial y gráficos
- [ ] Gráficos de sparkline inline (historial de CPU/RAM)
- [ ] Retención de historial de métricas (últimos 60 puntos)
- [ ] Export de métricas a JSON/CSV

### v1.2 — Mejoras de UI
- [ ] Más temas de color (MATRIX, MINIMAL, DRACULA)
- [ ] Panels redimensionables con ratón
- [ ] Modo fullscreen por sección (zoom en CPU, zoom en procesos)

### v1.3 — Dashboard web
- [ ] HTTP endpoint con métricas en JSON
- [ ] Dashboard web embebido (HTML/WebSocket)
- [ ] Grafana-compatible metrics endpoint

### v2.0 — Monitoreo remoto
- [ ] Agente SSH/gRPC para monitorear hosts remotos
- [ ] Modo multi-host dashboard
- [ ] Alertas (email/Slack/webhook) cuando se superan umbrales

### v2.1 — Integración Docker
- [ ] Listar contenedores Docker activos
- [ ] Métricas por contenedor (CPU/RAM)
- [ ] Integración con Docker API socket

### v2.2 — IA integrada
- [ ] Análisis de patrones de uso
- [ ] Detección de anomalías (picos inusuales)
- [ ] Recomendaciones de optimización

### v3.0 — Plugin system
- [ ] API de plugins para módulos custom
- [ ] Plugin marketplace
- [ ] Módulos: GPU (NVML), sensors custom, base de datos

---

## 📁 Estructura de archivos generados

```
~/.syspulse/
├── logs/
│   ├── syspulse.log
│   └── syspulse.2025-01-01.log
├── exports/
│   └── metrics-2025-01-01.json
└── config.properties
```

---

## 🐛 Troubleshooting

**Temperatura muestra N/A:**
```bash
# Verificar que los sensores existen
ls /sys/class/thermal/
cat /sys/class/thermal/thermal_zone0/temp

# En algunas distros necesitas lm-sensors
sudo apt install lm-sensors
sudo sensors-detect
```

**Colores incorrectos:**
```bash
# Asegurarse de usar terminal con 256 colores
echo $TERM  # debe ser xterm-256color o similar
export TERM=xterm-256color
java -jar syspulse.jar
```

**Sin permisos para leer temperatura:**
```bash
# Agregar usuario al grupo de temperatura (Fedora/RHEL)
sudo usermod -a -G video $USER
```

---

## 📄 Licencia

MIT License - McLovin / Sosystec 2025
