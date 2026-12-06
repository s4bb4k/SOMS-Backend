# SOMS — Serverless Order Management System

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-green)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2026.0.0-green)
![AWS](https://img.shields.io/badge/AWS-Serverless-FF9900)
![Terraform](https://img.shields.io/badge/Terraform-IaC-844FBA)
![k6](https://img.shields.io/badge/k6-Performance-7D64FF)
![Estado](https://img.shields.io/badge/Estado-Implementado-success)

## 1. Información general

SOMS (Serverless Order Management System) es un prototipo académico de gestión distribuida de pedidos, desarrollado en el marco de la asignatura Computación Distribuida de la Universidad del Valle.

El proyecto implementa una arquitectura serverless orientada a eventos sobre Amazon Web Services (AWS), con el propósito de desacoplar la recepción de solicitudes del procesamiento de pedidos, garantizar su persistencia y evaluar el comportamiento del sistema ante diferentes escenarios de carga y fallos.

## 2. Objetivos

- Implementar una arquitectura distribuida orientada a eventos.
- Desacoplar la recepción y el procesamiento de pedidos.
- Garantizar la persistencia atómica mediante el patrón Transactional Outbox.
- Implementar procesamiento idempotente de eventos.
- Incorporar mecanismos de reintento y aislamiento de mensajes fallidos.
- Evaluar el rendimiento, la recuperabilidad y la tolerancia a fallos.
- Analizar la viabilidad económica de una solución serverless para un entorno académico.

## 3. Arquitectura de la solución

La arquitectura está compuesta por tres funciones Lambda independientes, servicios administrados de AWS y mecanismos de comunicación asíncrona.

El flujo principal del sistema es el siguiente:

1. El cliente obtiene un token de acceso mediante Amazon Cognito.
2. Amazon API Gateway valida el token JWT y recibe la solicitud HTTP.
3. La función Lambda API registra el pedido y su evento Outbox mediante una transacción de DynamoDB.
4. DynamoDB Streams detecta la creación del evento.
5. La función Lambda Publisher publica el evento en Amazon EventBridge.
6. EventBridge dirige el evento hacia Amazon SQS.
7. La función Lambda Worker procesa el mensaje y actualiza el pedido.
8. El cliente consulta el estado final mediante la API.

Los mensajes que no pueden procesarse después de los reintentos configurados son enviados a una Dead Letter Queue (DLQ).

Amazon CloudWatch proporciona capacidades de monitorización y Amazon SNS permite emitir notificaciones ante condiciones de alarma.

## 4. Tecnologías utilizadas

| Tecnología | Versión o configuración | Propósito |
|---|---|---|
| Java | 21 | Lenguaje de programación |
| Spring Boot | 4.2.0 | Desarrollo de aplicaciones |
| Spring Cloud | 2026.0.0 | Integración con funciones Lambda |
| AWS SDK for Java | 2.55.8 | Integración con servicios AWS |
| Maven | Multimódulo | Gestión de dependencias y compilación |
| Terraform | 1.17.2 | Infraestructura como código |
| AWS Provider | 6.75.0 | Aprovisionamiento de recursos |
| AWS CLI | 2.43.0 | Administración de servicios AWS |
| JUnit y Mockito | Gestionadas por Maven | Pruebas automatizadas |
| Postman | Cliente REST | Pruebas funcionales |
| Grafana k6 | 2.4.0 | Pruebas de rendimiento |
| Git y GitHub | — | Control de versiones |

## 5. Servicios AWS utilizados

| Servicio | Responsabilidad |
|---|---|
| Amazon API Gateway | Exposición de la API HTTP |
| Amazon Cognito | Autenticación mediante JWT |
| AWS Lambda | Ejecución de API, Publisher y Worker |
| Amazon DynamoDB | Persistencia de pedidos y eventos |
| DynamoDB Streams | Captura de cambios en la base de datos |
| Amazon EventBridge | Enrutamiento de eventos |
| Amazon SQS | Procesamiento asíncrono de mensajes |
| Amazon SQS DLQ | Aislamiento de mensajes fallidos |
| Amazon CloudWatch | Logs, métricas, alarmas y dashboard |
| Amazon SNS | Notificaciones de alarmas |
| AWS IAM | Gestión de permisos y roles |

## 6. Estructura del repositorio

```text
SOMS-Backend/
├── .github/
├── docs/
│   ├── architecture/
│   ├── decisions/
│   └── evidence/
├── infrastructure/
├── performance/
│   ├── scripts/
│   └── results/
├── soms-api/
├── soms-core/
├── soms-publisher/
├── soms-worker/
├── tests/
├── .gitignore
├── pom.xml
└── README.md
```

### 6.1. Módulos

| Módulo | Responsabilidad |
|---|---|
| soms-core | Dominio, puertos, casos de uso y servicios de aplicación |
| soms-api | API REST, creación y consulta de pedidos |
| soms-publisher | Procesamiento de eventos Outbox y publicación en EventBridge |
| soms-worker | Consumo de mensajes SQS y procesamiento idempotente de pedidos |
| infrastructure | Definición de infraestructura mediante Terraform |
| performance | Scripts, resultados y evidencias de rendimiento |
| docs | Documentación y evidencias técnicas |

## 7. Patrones y mecanismos implementados

- Arquitectura de puertos y adaptadores.
- Arquitectura orientada a eventos.
- Transactional Outbox.
- Persistencia transaccional.
- Procesamiento asíncrono.
- Idempotencia del consumidor.
- Actualizaciones condicionales de DynamoDB.
- Reintentos automáticos.
- Dead Letter Queue.
- Respuesta parcial ante fallos de lotes SQS.
- Infraestructura como código.
- Autenticación mediante JWT.
- Monitorización y alertas.

## 8. Requisitos previos

Para compilar, ejecutar y desplegar el proyecto se requiere:

- JDK 21.
- Apache Maven.
- Git.
- AWS CLI compatible con `aws login`.
- Terraform.
- Una cuenta AWS con permisos suficientes.
- Grafana k6 para las pruebas de rendimiento.

IntelliJ IDEA y Postman son herramientas recomendadas para el desarrollo y las pruebas funcionales.

## 9. Compilación del proyecto

Clonar el repositorio y ejecutar desde su directorio raíz:

```bash
mvn clean install
```

Este comando compila los módulos y ejecuta las pruebas unitarias configuradas en Maven.

Las pruebas de integración que requieren recursos AWS deben ejecutarse de manera independiente.

Para generar los artefactos destinados a AWS Lambda:

```bash
mvn clean package
```

Los archivos JAR correspondientes se generan en los directorios `target` de los módulos API, Publisher y Worker, utilizando el clasificador `aws`.

## 10. Configuración del ambiente AWS

El ambiente utilizado durante el desarrollo presenta la siguiente configuración:

| Parámetro | Valor |
|---|---|
| Proyecto | soms |
| Ambiente | dev |
| Región | us-east-2 |
| Perfil AWS CLI | soms-dev |
| Tabla DynamoDB | soms-dev-orders |
| Event Bus | soms-dev-events |
| Cola principal | soms-dev-orders-queue |
| Dead Letter Queue | soms-dev-orders-dlq |

Autenticarse mediante AWS CLI:

```powershell
aws login --profile soms-dev --region us-east-2
```

Verificar la sesión:

```powershell
aws sts get-caller-identity --profile soms-dev --region us-east-2
```

Las credenciales, contraseñas, tokens y archivos locales de configuración no deben almacenarse en el repositorio.

## 11. Despliegue de infraestructura

La infraestructura se encuentra definida en el directorio `infrastructure`.

Antes de realizar el despliegue, se deben generar los artefactos Java y configurar las variables de Terraform correspondientes al ambiente.

```powershell
cd infrastructure
terraform init
terraform validate
terraform plan "-out=deploy.tfplan"
terraform apply "deploy.tfplan"
```

El despliegue requiere configurar las variables locales, incluyendo el correo destinado a las notificaciones SNS.

Para consultar los recursos aprovisionados:

```powershell
terraform output
```

Los recursos existentes que hayan sido creados manualmente deben importarse al estado de Terraform antes de intentar administrarlos mediante esta herramienta.

Los archivos de estado y planes de Terraform no se incluyen en el control de versiones.

## 12. Ejecución local

Configurar las variables de ambiente:

```powershell
$env:AWS_PROFILE = "soms-dev"
$env:AWS_REGION = "us-east-2"
$env:ORDERS_TABLE_NAME = "soms-dev-orders"
```

Ejecutar la aplicación API:

```powershell
mvn -pl soms-api spring-boot:run
```

La aplicación también puede ejecutarse desde IntelliJ IDEA mediante la clase `SomsApiApplication`.

La ejecución local utiliza la tabla DynamoDB configurada. El procesamiento asíncrono completo requiere que los servicios AWS correspondientes estén desplegados.

## 13. API REST

| Método | Endpoint | Descripción |
|---|---|---|
| POST | /orders | Crear un pedido |
| GET | /orders/{id} | Consultar un pedido |

En el ambiente desplegado, ambos endpoints requieren un token de acceso válido emitido por Amazon Cognito.

### 13.1. Crear un pedido

**Solicitud**

```json
{
  "customerId": "C001",
  "productId": "P001",
  "quantity": 2
}
```

**Respuesta HTTP 202 Accepted**

```json
{
  "orderId": "uuid-del-pedido",
  "customerId": "C001",
  "productId": "P001",
  "quantity": 2,
  "status": "PENDING",
  "version": 1
}
```

### 13.2. Consultar un pedido

**Respuesta HTTP 200 OK**

```json
{
  "orderId": "uuid-del-pedido",
  "customerId": "C001",
  "productId": "P001",
  "quantity": 2,
  "status": "COMPLETED",
  "version": 2
}
```

### 13.3. Códigos de respuesta

| Código | Descripción |
|---|---|
| 200 | Consulta exitosa |
| 202 | Pedido aceptado |
| 400 | Solicitud inválida |
| 401 | Autenticación requerida o inválida |
| 404 | Pedido no encontrado |

## 14. Estrategia de pruebas

Durante el desarrollo se realizaron las siguientes actividades de validación:

- Pruebas unitarias del dominio y los adaptadores.
- Pruebas de integración con DynamoDB.
- Validación de atomicidad del Transactional Outbox.
- Pruebas funcionales de la API.
- Validación de autenticación.
- Pruebas de procesamiento asíncrono.
- Validación de idempotencia del consumidor.
- Pruebas de reintentos y envío de mensajes a la DLQ.
- Validación de alarmas y notificaciones.
- Pruebas de concurrencia.
- Simulación de carga semanal.
- Validación de recuperabilidad de pedidos.

## 15. Resultados de rendimiento

Se realizaron cinco ejecuciones por cada escenario de concurrencia, utilizando lotes de 1, 10 y 50 usuarios concurrentes.

Adicionalmente, se realizó una simulación comprimida de siete jornadas de operación.

### 15.1. Resultados consolidados

| Escenario | Pedidos | Aceptación p50 (ms) | Aceptación p95 (ms) | Finalización p50 (ms) | Finalización p95 (ms) |
|---|---:|---:|---:|---:|---:|
| C01 | 5 | 194,46 | 337,10 | 2.755,00 | 3.087,20 |
| C02 | 50 | 173,78 | 10.876,81 | 3.300,00 | 13.374,95 |
| C03 | 250 | 165,03 | 11.307,93 | 2.926,50 | 13.698,85 |
| WEEK-R02 | 304 | 137,64 | 159,82 | 2.274,00 | 3.238,85 |

Los resultados incluyen el efecto de los Cold Starts de AWS Lambda. El tiempo de finalización corresponde al tiempo observado por el cliente hasta detectar el estado COMPLETED.

### 15.2. Recuperabilidad

| Experimento | Aceptados | Recuperados |
|---|---:|---:|
| Pruebas de concurrencia | 305 | 305 |
| WEEK-R01 | 74 | 74 |
| WEEK-R02 | 304 | 304 |
| **Total** | **683** | **683** |

Se obtuvo una recuperabilidad final del 100 % de los pedidos aceptados en estos experimentos.

La primera simulación semanal presentó errores asociados a la expiración del token de autenticación. El pedido cuya recuperación quedó pendiente fue consultado posteriormente, confirmando su estado COMPLETED.

La segunda simulación procesó 304 pedidos sin errores HTTP, superando en cuatro pedidos la carga planificada de 300. Por tanto, se considera exitosa operativamente, aunque no cumplió el umbral exacto de volumen configurado.

## 16. Evidencias

Los resultados y evidencias se encuentran disponibles en:

| Directorio | Contenido |
|---|---|
| [docs/evidence](docs/evidence/) | Evidencias de integración, atomicidad, monitorización y costos |
| [performance/scripts](performance/scripts/) | Scripts de pruebas k6 |
| [performance/results](performance/results/) | Logs, resultados JSON y consolidados CSV |

Los resultados globales de rendimiento se encuentran en:

[final-performance-results.csv](performance/results/final-performance-results.csv)

## 17. Consideraciones económicas

La solución utiliza servicios administrados de AWS y recursos configurados bajo un modelo serverless.

Durante la revisión inicial de facturación posterior a las pruebas no se observaron importes pendientes de pago en la cuenta AWS.

Este resultado corresponde al ambiente académico evaluado y no representa una garantía de costo cero para ambientes productivos. La facturación puede presentar retrasos y los créditos promocionales tienen una vigencia limitada.

## 18. Limitaciones conocidas

- Los Cold Starts incrementan la latencia de algunas solicitudes.
- La idempotencia se implementó en el procesamiento de pedidos, no en la recepción de solicitudes HTTP.
- La autenticación JWT no incluye autorización individual por propietario del pedido.
- Se validó el envío de mensajes fallidos a la DLQ, pero no su recuperación mediante redrive.
- La simulación semanal representa una carga comprimida y no siete días reales de disponibilidad.
- Los resultados corresponden a un prototipo académico y no constituyen una certificación de capacidad productiva.
- Los recursos AWS requieren seguimiento de consumo, configuración y vigencia de créditos.

## 19. Estado del proyecto

El prototipo se encuentra implementado, desplegado y validado mediante pruebas funcionales, de integración, rendimiento y tolerancia a fallos dentro del alcance académico definido.

## 20. Autor

**Christian Andres Morales Mera**

Universidad del Valle

Asignatura: Computación Distribuida

2026