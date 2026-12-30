-- Servicio de Productos: esquema inicial

CREATE TABLE producto (
    id              UUID            PRIMARY KEY,
    sku             VARCHAR(64)     NOT NULL,
    nombre          VARCHAR(200)    NOT NULL,
    descripcion     TEXT,
    precio          NUMERIC(19,4)   NOT NULL CHECK (precio >= 0),
    moneda          CHAR(3)         NOT NULL DEFAULT 'USD',
    categoria       VARCHAR(100)    NOT NULL,
    activo          BOOLEAN         NOT NULL DEFAULT TRUE,
    version         BIGINT          NOT NULL DEFAULT 0,   -- bloqueo optimista y versionProducto de los eventos
    creado_en       TIMESTAMPTZ     NOT NULL DEFAULT now(),
    actualizado_en  TIMESTAMPTZ     NOT NULL DEFAULT now()
);

-- El SKU no se reutiliza ni siquiera tras la eliminación lógica (ADR-0005).
CREATE UNIQUE INDEX ux_producto_sku ON producto (UPPER(sku));
CREATE INDEX ix_producto_categoria ON producto (categoria) WHERE activo;

CREATE TABLE historial_precio (
    id              UUID            PRIMARY KEY,
    producto_id     UUID            NOT NULL REFERENCES producto (id),
    precio          NUMERIC(19,4)   NOT NULL CHECK (precio >= 0),
    moneda          CHAR(3)         NOT NULL,
    vigente_desde   TIMESTAMPTZ     NOT NULL DEFAULT now(),
    modificado_por  VARCHAR(100)    NOT NULL
);

CREATE INDEX ix_historial_precio_producto ON historial_precio (producto_id, vigente_desde DESC);

CREATE TABLE usuario (
    id              UUID            PRIMARY KEY,
    nombre_usuario  VARCHAR(100)    NOT NULL UNIQUE,
    clave_hash      VARCHAR(100)    NOT NULL,
    rol             VARCHAR(20)     NOT NULL CHECK (rol IN ('ADMIN', 'USUARIO')),
    activo          BOOLEAN         NOT NULL DEFAULT TRUE,
    creado_en       TIMESTAMPTZ     NOT NULL DEFAULT now()
);

-- Outbox transaccional (ADR-0003): el evento se guarda en la misma transacción que el cambio.
CREATE TABLE evento_saliente (
    secuencia       BIGINT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,  -- orden de publicación
    id              UUID            NOT NULL UNIQUE,                           -- eventoId
    agregado_id     UUID            NOT NULL,                                  -- clave de partición (productoId)
    tipo            VARCHAR(60)     NOT NULL,
    topico          VARCHAR(100)    NOT NULL,
    carga           JSONB           NOT NULL,
    creado_en       TIMESTAMPTZ     NOT NULL DEFAULT now(),
    publicado_en    TIMESTAMPTZ
);

CREATE INDEX ix_evento_saliente_pendientes ON evento_saliente (secuencia) WHERE publicado_en IS NULL;
