# ADR-0005: Eliminación lógica y reglas de stock

- Estado: Aceptada
- Fecha: 2026-12-16

## Contexto
El enunciado dice "borrar un producto de la base de datos". Un borrado físico destruye el historial de precios y deja
huérfanos los movimientos de inventario.

## Decisión (desviación consciente del enunciado)
`DELETE /api/productos/{id}` marca `activo = false`, conserva el historial y emite `ProductoEliminado`. El SKU no se
reutiliza. Inventario desactiva su réplica: rechaza movimientos nuevos pero mantiene el stock y el historial consultables.

**Stock.** Cada movimiento se aplica con un único `UPDATE` atómico y condicionado
(`... WHERE producto_id = :id AND stock_actual >= :n` para las salidas), en la misma transacción que la inserción del
`MovimientoInventario` y del evento. El `CHECK (stock_actual >= 0)` es solo una segunda línea de defensa.

## Razones
- La integridad del historial prima sobre el borrado literal.
- Un `UPDATE` condicionado evita leer-y-luego-escribir y no necesita bloqueos explícitos.

## Consecuencias
- Si se exigiera borrado físico, se haría solo en Productos; Inventario mantendría igualmente la desactivación.
- Los listados filtran por `activo = true`.
