-- El filtro por categoría no distingue mayúsculas y los listados se ordenan por nombre.
DROP INDEX ix_producto_categoria;
CREATE INDEX ix_producto_categoria ON producto (lower(categoria), lower(nombre), id) WHERE activo;
CREATE INDEX ix_producto_nombre ON producto (lower(nombre), id) WHERE activo;
