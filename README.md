# Sistema de Inventario

Dos microservicios independientes, **Productos** e **Inventario**, sincronizados mediante eventos (Kafka).
Stack: Java 21, Quarkus 3.40 (LTS), PostgreSQL 17, Redis 7, Kafka (KRaft) y Docker Compose.

> **Estado:** estructura, build, contratos y orquestación, más el servicio de Inventario
> (dominio, casos de uso y adaptadores, con pruebas). Productos se implementa sobre esta base (ver [Estado de implementación](#estado-de-implementación)).

## Arquitectura

![arquitectura.png](docs/arquitectura.png)

Secuencias detalladas en [docs/flujos-de-eventos.md](docs/flujos-de-eventos.md).

## Estructura del repositorio

```
sistema-inventario/
├── docker-compose.yml          # ecosistema completo (BD, Redis, Kafka, servicios)
├── .env.example                # variables personalizables (todas con default en el compose)
├── Makefile                    # atajos: levantar, pruebas, cobertura...
├── contratos/                  # JSON Schema de los eventos (fuente de verdad)
├── docs/
│   ├── decisiones/             # ADR-0001 … ADR-0006
│   ├── flujos-de-eventos.md    # diagramas de secuencia
│   └── cobertura/              # informes de cobertura (generados con `make cobertura`)
├── docker/claves-jwt/          # contenedor que genera las claves RSA
├── servicio-productos/         # Quarkus · hexagonal
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/sistemainventario/productos/
│       │   ├── dominio/         (modelo, evento, excepcion)
│       │   ├── aplicacion/      (casodeuso, comando, resultado, puerto/{entrada,salida})
│       │   └── infraestructura/ (entrada/rest, salida/{persistencia,mensajeria,tasas,cache}, seguridad, configuracion)
│       ├── main/resources/      (application.properties, db/migration/V1__…sql)
│       └── test/java/…/ArquitecturaTest.java
└── servicio-inventario/        # misma estructura; añade infraestructura/entrada/mensajeria
```

Cada paquete tiene un `package-info.java` que documenta su responsabilidad.

## Cómo ejecutar

Requisitos: Docker con Compose v2.

```bash
docker compose up --build        # o: make levantar
```

No requiere preparación previa: un contenedor de inicialización genera las claves JWT, Flyway migra las bases de datos
al arrancar y los tópicos se crean explícitamente. Inventario **no** depende de Productos para arrancar.

| Recurso | URL |
|---|---|
| Productos (API) | http://localhost:8081/api/docs |
| Inventario (API) | http://localhost:8082/api/docs |
| Salud | `/q/health/ready` en cada servicio |

Usuarios iniciales de desarrollo: `admin` / `admin123` (rol `ADMIN`) y `usuario` / `usuario123` (rol `USUARIO`).
`docker compose down -v` (o `make limpiar`) borra los datos y las claves.

**Desarrollo local de un servicio:** `make infra` levanta solo la infraestructura y genera claves en `./.claves`;
luego `mvn quarkus:dev` dentro de cada servicio (puertos 8081 y 8082).

## API

| Servicio | Método y ruta | Rol |
|---|---|---|
| Productos | `POST /api/auth/iniciar-sesion` | público |
| Productos | `POST /api/productos` | ADMIN |
| Productos | `GET /api/productos?categoria=&moneda=` | USUARIO, ADMIN |
| Productos | `GET /api/productos/{id}?moneda=` | USUARIO, ADMIN |
| Productos | `PUT /api/productos/{id}` | ADMIN |
| Productos | `DELETE /api/productos/{id}` (eliminación lógica) | ADMIN |
| Productos | `GET /api/productos/{id}/historial-precios?moneda=` | USUARIO, ADMIN |
| Inventario | `POST /api/inventario/{productoId}/movimientos` (`ENTRADA` / `SALIDA`) | ADMIN |
| Inventario | `GET /api/inventario/{productoId}/stock` | USUARIO, ADMIN |
| Inventario | `GET /api/inventario/{productoId}/movimientos` | USUARIO, ADMIN |

Errores de negocio en formato `application/problem+json` (400, 404, 409 y 503); 401 y 403 no llevan cuerpo. Eventos: [contratos/README.md](contratos/README.md).

## Convenciones

- **Idioma:** el dominio va en español (entidades, campos, endpoints, eventos, tablas y roles). La infraestructura
  conserva el vocabulario técnico estándar (`Repository`, `Outbox`).
- **Identificadores en ASCII:** sin tildes ni ñ (`descripcion`, `categoria`) para evitar problemas de codificación en
  base de datos, JSON y tópicos.
- **Dependencias:** `dominio` ← `aplicacion` ← `infraestructura`; verificado por `ArquitecturaTest` en cada build.
  `dominio` y `aplicacion` solo usan el JDK: sin anotaciones de framework (ver ADR-0002).
- **Commits:** Conventional Commits (`feat(productos): ...`, `fix(inventario): ...`, `docs: ...`).
- **Migraciones:** solo hacia adelante y nunca se editan una vez publicadas (`V2__...`, `V3__...`).

## Pruebas y cobertura

```bash
make pruebas       # pruebas unitarias de ambos servicios
make cobertura     # mvn verify (umbral de líneas: 70 %) y copia de informes a docs/cobertura/
```

Las pruebas unitarias son JUnit 5 y AssertJ con dobles en memoria, sin arrancar Quarkus ni usar mocks.
Los adaptadores JDBC de Inventario se prueban contra un PostgreSQL real indicado en `PRUEBAS_BD_URL` (los objetivos de
`make` lo levantan). Trabajan en un esquema temporal propio. Sin esa variable se omiten y `mvn verify` no alcanza el umbral. JaCoCo genera `index.html` y `jacoco.csv`.
El umbral se ajusta con la propiedad `cobertura.minima` de cada `pom.xml`.

## Inventario: qué está implementado

| Caso de uso | Garantías |
|---|---|
| `RegistrarMovimiento` | `UPDATE` atómico de stock + movimiento + evento en el Outbox, en una transacción. La caché se invalida tras el commit |
| `ProcesarEventoProducto` | Idempotente por `eventoId`; descarta eventos obsoletos por `versionProducto`; el registro de idempotencia y el efecto se confirman o se revierten juntos |
| `ConsultarStock` | Un producto inactivo sigue siendo consultable |
| `ConsultarMovimientos` | Paginado (máx. 100), del más reciente al más antiguo |

## Decisiones de diseño

| ADR | Tema |
|---|---|
| [0001](docs/decisiones/ADR-0001-monorepo-servicios-independientes.md) | Monorepo con servicios independientes |
| [0002](docs/decisiones/ADR-0002-arquitectura-hexagonal.md) | Arquitectura hexagonal, Java 21 y Quarkus LTS |
| [0003](docs/decisiones/ADR-0003-mensajeria-outbox-idempotencia.md) | Kafka, Outbox e idempotencia |
| [0004](docs/decisiones/ADR-0004-autenticacion-jwt-rs256.md) | JWT con RS256 |
| [0005](docs/decisiones/ADR-0005-eliminacion-logica-y-stock.md) | Eliminación lógica y reglas de stock |
| [0006](docs/decisiones/ADR-0006-cache-y-conversion-de-moneda.md) | Caché y conversión de moneda |

## Estado de implementación

- [x] Estructura de módulos y reglas de arquitectura (ArchUnit)
- [x] Build Maven, Dockerfiles multietapa y CI
- [x] Esquemas de base de datos (Flyway) y contratos de eventos
- [x] `docker-compose.yml` con inicialización de claves y tópicos
- [x] Dominio y casos de uso de Productos
- [x] Dominio y casos de uso de Inventario y sus adaptadores (92 pruebas; ver [Inventario](#inventario-qué-está-implementado))
- [x] Productos: adaptadores REST, persistencia y seguridad (emisión de JWT, sembrado de usuarios)
- [x] Productos: Outbox (publicador)
- [x] Cliente de tasas, cachés y conversión de moneda
- [x] Prueba de extremo a extremo con `docker compose` e informe de cobertura

## Atribución

Tasas de cambio: [exchangerate-api.com](https://www.exchangerate-api.com) (endpoint abierto, requiere atribución).
