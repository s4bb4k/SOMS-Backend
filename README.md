# SOMS-Backend
Base inicial multimódulo para Serverless Order Management System.

## Inicio local
Requiere JDK 21 y Maven instalado. Abrir el pom.xml raíz en IntelliJ como proyecto Maven.
Ejecutar `mvn clean install` desde la raíz. Ejecutar `SomsApiApplication` desde IntelliJ o `mvn -pl soms-api spring-boot:run` después de instalar los módulos. Consultar http://localhost:8080/health.

## Módulos
- core: dominio Java puro, puerto y caso de uso de consulta, pruebas iniciales.
- api: aplicación Spring Boot y health HTTP local.
- publisher y worker: aplicaciones base sin procesamiento implementado.

## Pendientes
Validar resolución de Spring Boot 4.2.0 / Cloud 2026.0.0 en Maven; versiones conservadas según decisión previa. AWS SDK 2.31.54 provisional: actualizar para aws login antes de integrar DynamoDB. Implementar adaptadores, funciones Lambda, empaquetado específico AWS, outbox transaccional, EventBridge, SQS, idempotencia, Terraform y pruebas de carga. El health MVC es local, no un handler Lambda. No se crean recursos AWS. No incluye Maven Wrapper; se puede copiar del proyecto original o generar con Maven.
Región prevista us-east-2, perfil soms-dev, tabla soms-dev-orders.
