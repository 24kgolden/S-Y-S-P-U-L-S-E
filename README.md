<div align="center">

```
╭──────────────────────────────────────────╮
│                                          │
│        ◈  S Y S P U L S E  ◈           │
│                                          │
│   Advanced Linux System Monitor CLI     │
│                                          │
╰──────────────────────────────────────────╯
```

[![Java](https://img.shields.io/badge/Java-21+-orange?style=flat-square&logo=openjdk)](https://openjdk.org/)
[![Maven](https://img.shields.io/badge/Maven-3.8+-blue?style=flat-square&logo=apachemaven)](https://maven.apache.org/)
[![OSHI](https://img.shields.io/badge/OSHI-6.6.1-green?style=flat-square)](https://github.com/oshi/oshi)
[![Lanterna](https://img.shields.io/badge/Lanterna-3.1.2-cyan?style=flat-square)](https://github.com/mabe02/lanterna)
[![License](https://img.shields.io/badge/License-MIT-yellow?style=flat-square)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Linux-lightgrey?style=flat-square&logo=linux)](https://kernel.org/)

**Monitor de sistema para Linux en tiempo real, estilo cyberpunk/dashboard**  
*Inspirado en btop · htop · glances · neofetch*

</div>

---

## ¿Qué es SysPulse y por qué ese nombre?

SysPulse es un monitor de sistema para Linux que corre directamente en la terminal. Sin interfaz gráfica, sin navegador, sin dependencias externas más allá de Java: solo una ventana de terminal y métricas en tiempo real.

La idea nació de la necesidad de tener una herramienta que fuera más visual que `top`, más ligera que `glances`, y con un estilo más moderno que `htop`. Algo que al abrirlo se sintiera como un panel de control real, no como una salida de texto genérica.

**¿Por qué "SysPulse"?**

El nombre combina dos palabras con intención:

- **Sys** — abreviatura de *System*. Es directo: esta herramienta vive en el sistema, lo observa y lo interpreta.
- **Pulse** — pulso. Igual que el pulso cardíaco es la señal más inmediata de que algo está vivo y funcionando, SysPulse es esa señal constante que te dice cómo está tu sistema en cada momento: si respira con calma o si está al límite.

La combinación también refleja el ritmo de la aplicación: un latido cada segundo, recolectando datos, actualizando el dashboard, manteniéndote informado sin interrumpirte. No es un log que lees después. Es el pulso de tu máquina, en vivo, frente a ti.

---

## Vista previa

```
╭─────────────────────────────────────────────────────────────────────────────────╮
│                              ◈ SysPulse ◈                                      │
│  dev-server  Ubuntu 24.04 LTS  up: 3d 14h 22m        kernel: 6.8.0  java: 21  │
├─────────────────────────────────────────────────────────────────────────────────┤
╭─ CPU ──────────────────────────────────╮╭─ MEM ────────────────────────────────╮
│ Total ███████████░░░░░░░░  72.1%      ││ RAM   ███████████████░░░  74.1%      │
│ Freq  3.60 GHz  (4 cores / 8 threads) ││ Used  11.8 GB / 16.0 GB             │
│ Load  1.24  0.87  0.72  (1/5/15m)     ││ Free  4.2 GB                        │
│ Cores:                                 ││ Swap  ████░░░░░░░░░░░░░  18.3%      │
│ C0 ████████░░ 72.1%  C1 ██░░░░  21.0% ││      2.9 GB / 16.0 GB              │
│ C2 ██████░░░░ 58.4%  C3 ░░░░░░   4.0% ││ CPU Temp  63°C                      │
╰────────────────────────────────────────╯╰─────────────────────────────────────╯
╭─ DISK ──────────────────────╮╭─ NET ──────────────────────────────────────────╮
│ /         ████░░░░░  42.0% ││ eth0    192.168.1.42                           │
│  210 GB / 500 GB  ext4     ││         ▲ 1.2 MB/s   ▼ 4.8 MB/s               │
│ /home     ██░░░░░░  21.0% ││ wlan0   10.0.0.15                              │
│  420 GB / 2.0 TB   ext4    ││         ▲ 0.1 KB/s   ▼ 12.3 KB/s              │
╰─────────────────────────────╯╰─────────────────────────────────────────────────╯
╭─ PROCESSES ─────────────────────────────────────────────────────────────────────╮
│ PID      NAME                 USER          CPU%      MEM       ST             │
│ ──────────────────────────────────────────────────────────────────────────────  │
│ 3421     firefox              mclovin      22.4%   512.0 MB    S              │
│ 1847     java                 mclovin       8.1%   256.3 MB    R              │
│ 2903     code                 mclovin       4.2%   312.0 MB    S              │
│ 891      Xorg                 root          2.1%    64.0 MB    S              │
╰─────────────────────────────────────────────────────────────────────────────────╯
  q:Salir  s:SortBy  r:Refresh  h:Help                   SysPulse v1.0.0
```

---

## Características

- **CPU** — Uso total, uso por núcleo, frecuencia actual/máxima, load average (1/5/15 min)
- **Memoria** — RAM usada/libre/disponible, swap, page cache, barras visuales
- **Disco** — Particiones montadas, espacio usado/libre, tipo de sistema de archivos
- **Red** — Velocidad de subida/bajada por interfaz, dirección IP, estado
- **Temperatura** — Sensor CPU via hwmon/thermal (requiere hardware compatible)
- **Procesos** — Top N procesos, ordenables por CPU/RAM/PID/nombre, estado
- **Sistema** — Hostname, kernel, uptime, arquitectura, versión Java
- **Sparklines** — Gráficos de tendencia Unicode en tiempo real: `▁▂▃▄▅▆▇█`
- **Alertas** — Notificación en log cuando se superan umbrales configurables
- **Exportación** — Métricas a JSON Lines (`.jsonl`) para análisis histórico

---

## Stack tecnológico

| Librería | Versión | Función |
|---|---|---|
| [OSHI](https://github.com/oshi/oshi) | 6.6.1 | Acceso a hardware/OS (CPU, RAM, disco, red, sensores) sin JNI manual |
| [Lanterna](https://github.com/mabe02/lanterna) | 3.1.2 | TUI framework: panels, colores RGB, doble buffer sin flickering |
| [JLine](https://github.com/jline/jline3) | 3.26.3 | Utilidades de terminal avanzadas |
| [SLF4J + Logback](https://logback.qos.ch/) | 2.0 / 1.5 | Logging a archivo (no contamina la TUI) |
| [Jackson](https://github.com/FasterXML/jackson) | 2.17 | Serialización JSON para exportación de métricas |
| [Lombok](https://projectlombok.org/) | 1.18 | Reducción de boilerplate (`@Builder`, `@Data`) |

---

## Requisitos

- **Java 21+** (LTS recomendado)
- **Maven 3.8+**
- **Linux** — Ubuntu, Fedora, Arch, Debian, etc.
- **Terminal con 256 colores** — xterm-256color, alacritty, kitty, etc.
- Mínimo **80×24** caracteres de ventana (recomendado 120×40+)

---

## Instalación

### Clonar y compilar

```bash
git clone https://github.com/tu-usuario/syspulse.git
cd syspulse
mvn clean package
```

El JAR ejecutable se genera en `target/syspulse-1.0.0.jar`.

### Ejecutar

```bash
java -jar target/syspulse-1.0.0.jar
```

Con colores forzados (si el terminal no los detecta):

```bash
TERM=xterm-256color java -jar target/syspulse-1.0.0.jar
```

Con más memoria (sistemas con muchos procesos):

```bash
java -Xmx128m -jar target/syspulse-1.0.0.jar
```

### Atajo global (opcional)

```bash
# Copiar a /usr/local/bin para ejecutar con 'syspulse' desde cualquier lugar
sudo cp target/syspulse-1.0.0.jar /usr/local/bin/syspulse.jar
echo '#!/bin/bash\njava -jar /usr/local/bin/syspulse.jar "$@"' | sudo tee /usr/local/bin/syspulse
sudo chmod +x /usr/local/bin/syspulse

# Ahora ejecuta con:
syspulse
```

---

## Atajos de teclado

| Tecla | Acción |
|---|---|
| `q` | Salir de SysPulse |
| `h` | Abrir / cerrar pantalla de ayuda |
| `s` | Ciclar orden de procesos: `CPU → MEM → PID → NAME` |
| `r` | Forzar refresco inmediato |
| `F5` | Pausar / reanudar actualización automática |
| `F10` | Exportar snapshot actual a JSON manualmente |
| `Esc` | Cerrar overlay activo |

---

## Configuración

SysPulse busca configuración en `~/.syspulse/config.properties`.  
Si no existe, usa los valores por defecto del classpath.

```properties
# Intervalo de actualización (milisegundos)
refresh.interval.ms=1000

# Máximo de procesos visibles
processes.max.displayed=10

# Orden de procesos: CPU, MEMORY, PID, NAME
processes.sort.by=CPU

# Tema de color: CYBERPUNK, MATRIX, CLASSIC, MINIMAL
ui.color.theme=CYBERPUNK

# Ancho de barras de progreso
ui.bar.width=20

# Mostrar uso por núcleo de CPU
cpu.show.per.core=true

# Exportación de métricas a JSON
export.metrics.enabled=false
export.interval.seconds=60

# Umbrales de alerta (porcentaje)
threshold.cpu.critical=90.0
threshold.ram.warning=75.0
threshold.ram.critical=90.0
threshold.disk.warning=80.0
threshold.temp.critical=85.0
```

---

## Arquitectura

```
com.syspulse/
│
├── app/
│   └── SysPulseApp.java          ← Entry point · loop de input · ciclo de vida
│
├── config/
│   └── AppConfig.java            ← Configuración centralizada (Singleton)
│
├── model/
│   └── SystemSnapshot.java       ← DTOs de métricas inmutables (Value Objects)
│
├── services/
│   ├── MetricsCollector.java     ← Interfaz base (Strategy pattern)
│   ├── OshiProvider.java         ← Singleton OSHI compartido
│   ├── DataCollectorService.java ← Orquestador + ScheduledExecutor
│   ├── SystemInfoCollector.java  ← Info estática del OS
│   ├── AlertService.java         ← Umbrales + anti-spam de alertas
│   ├── MetricsExporter.java      ← Exportación periódica a JSONL
│   └── MetricsHistory.java       ← Buffer circular + sparklines Unicode
│
├── cpu/        → CpuCollector.java        (delta de ticks como /proc/stat)
├── memory/     → MemoryCollector.java     (RAM + swap via GlobalMemory)
├── disk/       → DiskCollector.java       (particiones via OSFileStore)
├── network/    → NetworkCollector.java    (velocidad delta por interfaz)
├── process/    → ProcessCollector.java    (top N procesos con CPU% real)
├── temperature/→ TemperatureCollector.java (hwmon/thermal_zone)
│
├── ui/
│   ├── UiRenderer.java           ← Motor de renderizado Lanterna (doble buffer)
│   ├── ColorTheme.java           ← Paleta de colores cyberpunk (RGB)
│   ├── KeyboardHandler.java      ← Registry de atajos (Command pattern)
│   └── HelpOverlay.java          ← Overlay de ayuda superpuesto
│
└── utils/
    ├── FormatUtils.java          ← Formateo de bytes/tiempo/frecuencia
    └── BarRenderer.java          ← Barras de progreso Unicode + umbrales
```

### Patrones de diseño

| Patrón | Clase | Propósito |
|---|---|---|
| **Singleton** | `AppConfig`, `OshiProvider` | Una sola instancia costosa compartida entre módulos |
| **Strategy** | `MetricsCollector<T>` | Collectors intercambiables con mismo contrato |
| **Facade** | `DataCollectorService` | Oculta la complejidad de orquestación |
| **Observer** | `addSnapshotListener()` | UI reactiva desacoplada del colector |
| **Command** | `KeyboardHandler` | Atajos registrables y desacoplados de Lanterna |
| **Value Object** | `SystemSnapshot` | Inmutabilidad + thread-safety entre hilos |
| **Builder** | Todos los `@Builder` | Construcción explícita y legible de DTOs |

### Flujo de datos

```
ScheduledExecutor (cada 1000ms)
        │
        ▼
DataCollectorService.collectAndNotify()
        │
        ├──► AlertService.evaluate()      → logs si hay umbral superado
        ├──► MetricsHistory.add()         → buffer circular para sparklines
        ├──► MetricsExporter.addSnapshot() → buffer → flush periódico a JSONL
        └──► UiRenderer.render()          → doble buffer → screen.refresh()

Hilo principal (input polling ~60fps)
        │
        ▼
KeyboardHandler.handle(KeyStroke)
        │
        ├── 'q' → running = false
        ├── 'h' → HelpOverlay.show()
        ├── 's' → cycleSortOrder()
        └── ...
```

---

## Tests

```bash
mvn test
```

Suites incluidas:

- `FormatUtilsTest` — 15 tests de formateo (bytes, tiempo, porcentajes, frecuencia)
- `BarRendererTest` — 9 tests de barras de progreso y niveles de alerta
- `MetricsHistoryTest` — 6 tests del buffer circular y generación de sparklines

---

## Archivos generados

```
~/.syspulse/
├── config.properties        ← Configuración personalizada del usuario
├── logs/
│   ├── syspulse.log         ← Log actual
│   └── syspulse.2025-01-01.log  ← Rotación diaria (7 días)
└── exports/
    └── metrics-2025-01-01.jsonl ← Métricas exportadas en JSON Lines
```

---

## Solución de problemas

**Temperatura muestra N/A**

```bash
# Verificar sensores disponibles
ls /sys/class/thermal/
cat /sys/class/thermal/thermal_zone0/temp

# Instalar lm-sensors si es necesario
sudo apt install lm-sensors && sudo sensors-detect
```

**Colores incorrectos o ausentes**

```bash
echo $TERM   # debe ser xterm-256color o similar
export TERM=xterm-256color
java -jar syspulse.jar
```

**Sin permiso para leer temperatura (Fedora/RHEL)**

```bash
sudo usermod -a -G video $USER
# Reiniciar sesión
```

**La terminal queda corrupta tras cerrar con Ctrl+C**

```bash
reset
# o
tput reset
```

> Esto no debería ocurrir — SysPulse registra un `ShutdownHook` que restaura el terminal. Si ocurre, es un bug: abre un issue.

---

## Licencia

MIT License — libre para uso personal y comercial.  
Ver [LICENSE](LICENSE) para detalles.

---

<div align="center">

Construido con Java 21 · OSHI · Lanterna

*Inspirado en btop, htop, glances y neofetch*

</div>

---

## Topics

> Etiquetas sugeridas para el repositorio en GitHub.  
> Ve a **Settings → Topics** y añádelas una por una.

`java` `java-21` `linux` `cli` `terminal` `tui` `system-monitor` `dashboard` `htop` `btop` `oshi` `lanterna` `cyberpunk` `real-time` `cpu-monitor` `memory-monitor` `process-monitor` `network-monitor` `maven` `open-source`
