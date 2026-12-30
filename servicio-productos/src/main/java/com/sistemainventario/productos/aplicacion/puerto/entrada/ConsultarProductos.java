package com.sistemainventario.productos.aplicacion.puerto.entrada;

import com.sistemainventario.productos.aplicacion.resultado.HistorialConsultado;
import com.sistemainventario.productos.aplicacion.resultado.Pagina;
import com.sistemainventario.productos.aplicacion.resultado.ProductoConsultado;
import java.util.List;
import java.util.UUID;

/** Consultas del catálogo. {@code moneda} es opcional: si es nula, cada precio va en la moneda del producto. */
public interface ConsultarProductos {

    /** Productos activos; {@code categoria} es opcional y no distingue mayúsculas. {@code pagina} es base cero. */
    Pagina<ProductoConsultado> listar(String categoria, String moneda, int pagina, int tamano);

    ProductoConsultado obtener(UUID id, String moneda);

    /** Del precio más reciente al más antiguo. Convierte con la tasa ACTUAL. Incluye productos eliminados. */
    List<HistorialConsultado> historialPrecios(UUID id, String moneda);
}
