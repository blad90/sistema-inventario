# ADR-0001: Monorepo con servicios independientes

- Estado: Aceptada
- Fecha: 2026-12-16

## Contexto
El enunciado pide dos microservicios desacoplados y una entrega mediante un único enlace a un repositorio.

## Decisión
Un monorepo en el que cada servicio tiene su propio `pom.xml`, `Dockerfile`, esquema de base de datos y pruebas.
No hay POM padre ni librería compartida. Los contratos de eventos viven en `/contratos` como JSON Schema.

## Razones
- Un solo repositorio satisface la entrega y simplifica la revisión.
- Una librería compartida de DTO obligaría a desplegar los servicios en bloque; el contrato es el esquema, no el código.
- Cada servicio se construye y se prueba de forma aislada (matriz de CI).

## Consecuencias
- Hay duplicación mínima de configuración y de clases de evento, deliberada.
- La compatibilidad de los contratos se vigila por convención (ver `contratos/README.md`), no por el compilador.
