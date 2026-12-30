-- Servicio de Inventario: esquema inicial

-- Réplica local mínima del producto, alimentada por los eventos de Productos.
CREATE TABLE producto_inventario (
    producto_id       UUID          PRIMARY KEY,
    sku               VARCHAR(64)   NOT NULL,
    nombre            VARCHAR(200)  NOT NULL,
    categoria         VARCHAR(100)  NOT NULL,
    activo            BOOLEAN       NOT NULL DEFAULT TRUE,
    version_producto  BIGINT        NOT NULL,   -- descarta eventos obsoletos o fuera de orden
    stock_actual      BIGINT        NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),  -- segunda línea de defensa
    actualizado_en    TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE movimiento_inventario (
    id                UUID          PRIMARY KEY,
    producto_id       UUID          NOT NULL REFERENCES producto_inventario (producto_id),
    tipo              VARCHAR(10)   NOT NULL CHECK (tipo IN ('ENTRADA', 'SALIDA')),
    cantidad          BIGINT        NOT NULL CHECK (cantidad > 0),
    stock_resultante  BIGINT        NOT NULL CHECK (stock_resultante >= 0),
    motivo            VARCHAR(255),
    usuario           VARCHAR(100)  NOT NULL,
    creado_en         TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX ix_movimiento_producto_fecha ON movimiento_inventario (producto_id, creado_en DESC);

-- Idempotencia del consumidor (ADR-0003): se inserta en la misma transacción que el efecto.
CREATE TABLE evento_procesado (
    evento_id       UUID            PRIMARY KEY,
    tipo            VARCHAR(60)     NOT NULL,
    procesado_en    TIMESTAMPTZ     NOT NULL DEFAULT now()
);

CREATE TABLE evento_saliente (
    secuencia       BIGINT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id              UUID            NOT NULL UNIQUE,
    agregado_id     UUID            NOT NULL,
    tipo            VARCHAR(60)     NOT NULL,
    topico          VARCHAR(100)    NOT NULL,
    carga           JSONB           NOT NULL,
    creado_en       TIMESTAMPTZ     NOT NULL DEFAULT now(),
    publicado_en    TIMESTAMPTZ
);

CREATE INDEX ix_evento_saliente_pendientes ON evento_saliente (secuencia) WHERE publicado_en IS NULL;
