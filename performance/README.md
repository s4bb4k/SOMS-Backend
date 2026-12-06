# SOMS — Pruebas de rendimiento

## 1. Objetivo

Evaluar el comportamiento de la arquitectura distribuida de SOMS mediante escenarios de concurrencia, simulación de carga y validación de recuperabilidad de pedidos.

## 2. Herramientas

- Grafana k6 2.4.0.
- Amazon CloudWatch.
- AWS CLI.
- PowerShell.
- Amazon API Gateway.
- Amazon Cognito.

## 3. Estructura

```text
performance/
├── scripts/
│   ├── smoke-test.js
│   ├── load-test.js
│   └── weekly-simulation.js
├── results/
└── README.md
```

| Script | Propósito |
|---|---|
| smoke-test.js | Validación inicial y análisis de Cold Starts. |
| load-test.js | Pruebas con 1, 10 y 50 usuarios concurrentes. |
| weekly-simulation.js | Simulación comprimida de siete jornadas de operación. |

## 4. Configuración previa

Las pruebas requieren que la infraestructura AWS se encuentre desplegada y operativa.

Configurar las siguientes variables de ambiente desde PowerShell:

```powershell
$env:BASE_URL = "URL_DE_API_GATEWAY"
$env:ACCESS_TOKEN = Read-Host "Access Token" -MaskInput
```

El token debe corresponder a un usuario autenticado mediante Amazon Cognito y permanecer vigente durante la ejecución.

## 5. Ejecución de pruebas

Todos los comandos deben ejecutarse desde la raíz del repositorio.

### 5.1. Prueba inicial

```powershell
k6 run .\performance\scripts\smoke-test.js
```

### 5.2. Pruebas de concurrencia

Configurar el número de usuarios y el identificador de ejecución:

```powershell
$env:USERS = "1"
$env:RUN_ID = "C01-R01"
```

Ejecutar:

```powershell
k6 run --console-output ".\performance\results\$($env:RUN_ID).log" .\performance\scripts\load-test.js
```

Los escenarios definidos son:

| Escenario | Usuarios concurrentes | Repeticiones | Pedidos planificados |
|---|---:|---:|---:|
| C01 | 1 | 5 | 5 |
| C02 | 10 | 5 | 50 |
| C03 | 50 | 5 | 250 |
| Total | | 15 | 305 |

Cada repetición debe utilizar un identificador RUN_ID diferente.

### 5.3. Simulación semanal

```powershell
$env:RUN_ID = "WEEK-R01"

k6 run --console-output ".\performance\results\$($env:RUN_ID).log" .\performance\scripts\weekly-simulation.js
```

La distribución planificada corresponde a:

| Jornada | Pedidos |
|---|---:|
| Lunes | 10 |
| Martes | 20 |
| Miércoles | 30 |
| Jueves | 20 |
| Viernes | 50 |
| Sábado | 100 |
| Domingo | 70 |
| Total | 300 |

Cada jornada se representa mediante un intervalo de un minuto de generación de solicitudes.

La simulación no representa siete días reales de disponibilidad del sistema.

## 6. Métricas evaluadas

| Métrica | Descripción |
|---|---|
| order_acceptance_ms | Latencia de la solicitud de creación del pedido. |
| order_completion_ms | Tiempo observado hasta detectar el estado COMPLETED. |
| order_processing_ms | Tiempo observado desde la aceptación hasta la detección del estado final. |
| order_recovery_ms | Latencia de la consulta independiente de recuperación. |
| orders_accepted | Pedidos aceptados. |
| orders_completed | Pedidos completados. |
| orders_recovered | Pedidos recuperados mediante consulta. |
| orders_failed | Pedidos cuya validación presentó fallos. |
| requests_throttled | Solicitudes rechazadas mediante HTTP 429. |
| http_req_failed | Proporción de solicitudes HTTP fallidas. |

Los tiempos se expresan en milisegundos.

Las métricas de finalización y procesamiento incluyen el efecto del intervalo de consulta del cliente.

## 7. Resultados consolidados

| Escenario | Pedidos | Aceptación p50 | Aceptación p95 | Finalización p50 | Finalización p95 |
|---|---:|---:|---:|---:|---:|
| C01 | 5 | 194,46 | 337,10 | 2.755,00 | 3.087,20 |
| C02 | 50 | 173,78 | 10.876,81 | 3.300,00 | 13.374,95 |
| C03 | 250 | 165,03 | 11.307,93 | 2.926,50 | 13.698,85 |
| WEEK-R02 | 304 | 137,64 | 159,82 | 2.274,00 | 3.238,85 |

Los percentiles fueron calculados utilizando las observaciones individuales de cada escenario.

## 8. Recuperabilidad

| Experimento | Aceptados | Recuperados |
|---|---:|---:|
| Concurrencia | 305 | 305 |
| WEEK-R01 | 74 | 74 |
| WEEK-R02 | 304 | 304 |
| Total | 683 | 683 |

La recuperabilidad final de los pedidos aceptados fue del 100 %.

## 9. Incidencias y observaciones

- Los Cold Starts de AWS Lambda incrementaron las latencias de algunas solicitudes concurrentes.
- WEEK-R01 presentó errores asociados a la expiración del token de autenticación.
- El pedido pendiente de recuperación de WEEK-R01 fue consultado posteriormente, confirmando su estado COMPLETED.
- WEEK-R02 procesó 304 pedidos sin errores HTTP, aunque la carga planificada era de 300 pedidos.
- WEEK-R02 fue exitosa operativamente, pero no cumplió el umbral exacto de volumen configurado.
- WEEK-R01 fue excluida de la comparación consolidada de latencias.

## 10. Evidencias

El directorio results contiene los siguientes tipos de archivos:

| Archivo | Contenido |
|---|---|
| *-summary.json | Resultados y métricas de k6. |
| *.log | Registros de ejecución y evidencias de CloudWatch. |
| WEEK-R01-recovery.json | Evidencia de recuperación posterior. |
| WEEK-R02-consolidated.csv | Distribución de pedidos por jornada. |
| final-performance-results.csv | Percentiles globales por escenario. |

Consultar los [resultados consolidados](results/final-performance-results.csv).

## 11. Consideraciones

Las pruebas corresponden a un prototipo académico y no representan una certificación de capacidad productiva.

La reproducción de los experimentos puede generar consumo de recursos AWS y producir resultados diferentes debido a las condiciones de ejecución, escalamiento y Cold Starts.

No deben almacenarse credenciales, contraseñas ni tokens de autenticación en el repositorio.