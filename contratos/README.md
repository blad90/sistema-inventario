# Contratos de eventos

Fuente de verdad de los mensajes que intercambian los servicios. Cada servicio implementa su propia
serialización a partir de estos esquemas: **no existe una librería compartida**, para no acoplar los
despliegues (ver [ADR-0001](../docs/decisiones/ADR-0001-monorepo-servicios-independientes.md)).

## Tópicos

| Tópico | Productor | Consumidor | Clave | Eventos |
|---|---|---|---|---|
| `productos.eventos` | Productos | Inventario | `productoId` | `ProductoCreado`, `ProductoActualizado`, `ProductoEliminado` |
| `inventario.eventos` | Inventario | (ninguno obligatorio) | `productoId` | `InventarioAjustado` |
| `productos.eventos.inventario.dlq` | Inventario | operación | `productoId` | mensajes irrecuperables de `productos.eventos` |

Un tópico por agregado, no por tipo de evento: el orden solo se garantiza dentro de una partición, y separar
tipos en tópicos distintos rompería la secuencia creado → actualizado → eliminado.

## Garantías y reglas

- **Entrega al menos una vez.** Los duplicados son normales; el consumidor es idempotente por `eventoId`.
- **Orden por producto**, gracias a la clave de partición `productoId`.
- **Versión del producto.** Los eventos de producto llevan `versionProducto`; el consumidor ignora los que traen
  una versión menor o igual a la ya aplicada.
- **Estado completo, no deltas** en `ProductoActualizado`.
- **Evolución compatible:** solo se añaden campos opcionales. Un cambio incompatible incrementa `versionEsquema`
  y exige consumir ambas versiones durante la transición.
- **Sin precios en los eventos:** Inventario no los necesita y llevarlos acoplaría el contrato.

## Archivos

- [`sobre-evento.schema.json`](eventos/sobre-evento.schema.json)
- [`producto-creado.schema.json`](eventos/producto-creado.schema.json)
- [`producto-actualizado.schema.json`](eventos/producto-actualizado.schema.json)
- [`producto-eliminado.schema.json`](eventos/producto-eliminado.schema.json)
- [`inventario-ajustado.schema.json`](eventos/inventario-ajustado.schema.json)
