# ADR-0003: Kafka, Outbox transaccional y consumidor idempotente

- Estado: Aceptada
- Fecha: 2026-12-16

## Contexto
Los servicios se sincronizan por eventos. Guardar en la base de datos y publicar en el broker son dos escrituras
distintas: si falla una entre ambas, los servicios divergen. Además, el broker entrega al menos una vez.

## Decisión
- **Broker:** Kafka en modo KRaft, con un tópico por agregado (`productos.eventos`, `inventario.eventos`) y
  `productoId` como clave de partición.
- **Productor:** patrón Outbox. El evento se inserta en `evento_saliente` en la misma transacción que el cambio. Un
  publicador programado lo envía en orden de `secuencia`, con un bloqueo asesor de transacción de PostgreSQL para que solo
  una instancia publique a la vez. Espera la confirmación de cada mensaje y se detiene en el primer fallo, para no
  adelantar un evento posterior del mismo producto.
- **Consumidor:** idempotente. `evento_procesado` (PK `eventoId`) se inserta en la misma transacción que el efecto,
  con `INSERT ... ON CONFLICT DO NOTHING` y comprobando las filas afectadas. No se captura la violación de clave
  primaria: en PostgreSQL un error dentro de una transacción la deja abortada. Además se descartan eventos con
  `versionProducto` menor o igual a la aplicada. `eventoId` descarta reentregas del mismo mensaje; `versionProducto`
  descarta mensajes distintos pero obsoletos.
- **Sincronización de catálogo:** `ProductoCreado` y `ProductoActualizado` llevan el estado completo, así que se
  tratan igual (si no se conoce, se crea; si se conoce, se actualiza si la versión es posterior). Las escrituras de
  catálogo nunca tocan `stock_actual`, para no pisar un movimiento concurrente.
- **Errores:** los mensajes irrecuperables (JSON inválido, esquema desconocido) van a la DLQ
  `productos.eventos.inventario.dlq`; los fallos transitorios (base de datos caída) se reintentan sin límite,
  con espera exponencial de hasta 30 s, y no van a la DLQ. El resto de fallos va a la DLQ tras 5 intentos.

## Razones
- El orden por producto solo existe dentro de una partición; por eso la clave y un único tópico por agregado.
- El Outbox elimina la doble escritura sin necesitar transacciones distribuidas.
- Kafka se eligió sobre RabbitMQ por el orden por clave y la posibilidad de reprocesar. RabbitMQ sería más liviano de operar; con SmallRye Reactive Messaging el cambio de broker se limita a configuración y dependencia.

## Consecuencias
- `evento_saliente` y `evento_procesado` crecen sin límite: en producción necesitan una purga periódica.
- El consumo es secuencial: mientras se reintenta un mensaje, los siguientes esperan.
- La latencia de sincronización es del orden del intervalo del publicador (2 s por defecto).
- Un mensaje enviado a la DLQ rompe el orden solo para ese producto hasta que se resuelva manualmente.
- Un ajuste puede llegar antes de que Inventario procese `ProductoCreado`: se responde 404 con un mensaje que menciona la
  posible demora de sincronización (Inventario no puede distinguir "inexistente" de "aún no sincronizado").
