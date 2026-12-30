# Flujos de eventos

## Registro de producto y primer ajuste de stock

![admin-secuencia.png](../docs/admin-secuencia.png)

## Entrega duplicada: el consumidor es idempotente

![actualizcion-producto.png](../docs/actualizcion-producto.png)

## Reglas de consumo en Inventario

| Situación | Resultado |
|---|---|
| `eventoId` ya procesado | `DUPLICADO`: se descarta (ack) |
| `versionProducto` ≤ versión aplicada | `OBSOLETO`: se descarta (ack); el `eventoId` queda registrado |
| `ProductoCreado` o `ProductoActualizado` de un producto desconocido | `APLICADO`: se crea con el estado completo y stock 0 |
| `ProductoEliminado` de un producto desconocido | Se rechaza (`EventoNoAplicableException`): la transacción se revierte, el consumidor reintenta hasta 5 veces y luego lo envía a la DLQ |
| `UPDATE` de catálogo sin filas (otra actualización se adelantó) | `OBSOLETO` |
| JSON inválido o `versionEsquema` desconocida | A la DLQ (la validación del sobre es del adaptador de mensajería) |
| Base de datos no disponible | Se reintenta sin límite, no va a la DLQ |

La transacción abarca el registro del `eventoId` y el efecto. Si el efecto falla, el registro se revierte y el
reintento vuelve a procesar el evento; registrarlo fuera de la transacción lo daría por hecho y se perdería.
