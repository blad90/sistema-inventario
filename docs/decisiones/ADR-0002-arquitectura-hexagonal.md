# ADR-0002: Arquitectura hexagonal por servicio

- Estado: Aceptada
- Fecha: 2026-12-16

## Contexto
La lógica crítica (stock, idempotencia, historial de precios, conversión de moneda) debe poder probarse sin levantar
Quarkus, y la cobertura se pide como entregable.

## Decisión
Tres capas por servicio: `dominio` (reglas puras), `aplicacion` (casos de uso y puertos de salida) e
`infraestructura` (adaptadores de entrada y de salida). Las dependencias apuntan hacia dentro. `ArquitecturaTest`
(ArchUnit) hace fallar el build si se viola la regla. Stack: Java 21 y Quarkus 3.40 (LTS).

`dominio` y `aplicacion` no usan ninguna anotación ni clase de framework (solo el JDK). Los límites transaccionales
se piden al puerto `Transaccion`, y el ensamblaje de los casos de uso (productores CDI, `Clock`, adaptador de
`Transaccion`) vive en `infraestructura.configuracion`. La aplicación expone sus casos de uso como interfaces en
`aplicacion.puerto.entrada`; los adaptadores REST y de mensajería solo conocen esas interfaces.

## Razones
- Las pruebas unitarias del dominio y de los casos de uso son JUnit y Mockito puros: rápidas, sin arranque del framework.
- Con pruebas que no arrancan Quarkus, la cobertura se mide con el plugin estándar de JaCoCo sin configuración especial.
- Sin anotaciones de framework, los casos de uso se prueban con dobles en memoria que reproducen el contrato de los
  puertos (incluido el rollback de una transacción), sin mocks que fijen detalles de implementación.
- Inventario persiste con JDBC directo, no con JPA: sus operaciones críticas son sentencias SQL concretas (`UPDATE`
  condicionado con `RETURNING`, `ON CONFLICT`, bloqueo asesor) y así se prueban tal cual contra PostgreSQL.
- Los detalles de persistencia quedan en infraestructura; el dominio no depende del ORM ni del formato de la API.
- Se eligió la LTS de Quarkus sobre la 4.0 por estabilidad en un entregable que otros van a ejecutar.

## Consecuencias
- Más clases y mapeos que un CRUD directo sobre entidades. Es un coste aceptado a cambio de testabilidad.
- Los adaptadores deben cumplir los contratos que documentan los puertos (por ejemplo, el `UPDATE` atómico de stock y
  `INSERT ... ON CONFLICT DO NOTHING` de eventos procesados); `AdaptadoresPostgresTest` los verifica contra un PostgreSQL real
  (variable `PRUEBAS_BD_URL`; sin ella se omite).
- Las pruebas que sí necesiten Quarkus (`@QuarkusTest`) requerirán ajustar JaCoCo (clasificador de Quarkus); no se usan por ahora.
