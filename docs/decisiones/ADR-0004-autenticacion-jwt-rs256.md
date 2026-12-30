# ADR-0004: Autenticación JWT con RS256

- Estado: Aceptada
- Fecha: 2026-12-16

## Contexto
El enunciado exige JWT y dos roles, pero no define quién emite los tokens. Sin un endpoint de login, nadie obtiene un token.

## Decisión
Productos emite el JWT (`POST /api/auth/iniciar-sesion`) firmado con una clave privada RSA; ambos servicios lo validan con
la clave pública. Los roles viajan en el claim `groups` (`ADMIN`, `USUARIO`) y se aplican con `@RolesAllowed`.
Un contenedor de inicialización genera el par de claves en volúmenes separados: Inventario solo monta el de la pública.

## Razones
- Con HS256 un secreto compartido permitiría a Inventario emitir tokens; con RS256 solo valida.
- Un endpoint JWKS acoplaría la disponibilidad de Inventario a la de Productos.
- Un proveedor de identidad externo (Keycloak) queda fuera del alcance del caso.
- La autorización va por anotaciones y no por políticas de ruta (`quarkus.http.auth.permission`): en diciembre de 2026 se
  corrigieron dos fallos críticos de elusión de autorización en políticas basadas en ruta (Quarkus 3.40.2.1).

## Consecuencias
- Productos hospeda `usuario`; no hay un tercer servicio de identidad.
- Las claves se regeneran si se borran los volúmenes. En producción: secretos gestionados y rotación de claves.
- Las credenciales iniciales de los usuarios son de desarrollo y se sobrescriben por variables de entorno.
