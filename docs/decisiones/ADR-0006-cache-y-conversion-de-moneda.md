# ADR-0006: Caché y conversión de moneda

- Estado: Aceptada
- Fecha: 2026-12-16

## Contexto
El enunciado pide cachear listados de productos, precios, tasas de conversión y stock, y convertir precios a otra moneda.

## Decisión
- Redis con una base lógica por servicio (0 Productos, 1 Inventario), sin persistencia y con política `allkeys-lru`.
- Cachés: `productos-lista`, `productos-por-categoria`, `tasas-cambio`, `stock-producto`.
- Se cachea el precio en la moneda del producto y se **convierte al responder**; no se cachea por moneda.
- Invalidación **después del commit**; el TTL es solo una red de seguridad.
- Tasas: endpoint abierto de exchangerate-api.com (sin clave, una actualización diaria, requiere atribución), TTL de 6 h,
  con timeout, reintento y *fallback* a la última tasa conocida si el proveedor falla.
- Dinero con `BigDecimal`, escala 2 y redondeo `HALF_UP` explícito; la moneda se valida contra ISO 4217.

- Si Redis no responde, las consultas se resuelven contra la base de datos.

## Razones
- Cachear por moneda multiplica las entradas y las invalidaciones sin ventaja.
- Invalidar antes del commit puede repoblar la caché con datos viejos.
- Una sola actualización diaria de tasas hace innecesario un TTL corto; el *fallback* evita que la caída del proveedor tumbe las consultas.

## Consecuencias
- Una consulta de stock que se cruza con un movimiento puede dejar en caché el valor anterior hasta que venza el TTL
  (2 min). Los movimientos nunca deciden con datos de la caché.
- La conversión solo existe en Productos (el único con precios); Inventario no convierte nada.
- Con una clave de pago de exchangerate-api.com se cambia `TASAS_URL` y se añade la clave a la ruta; no hay otro cambio.
