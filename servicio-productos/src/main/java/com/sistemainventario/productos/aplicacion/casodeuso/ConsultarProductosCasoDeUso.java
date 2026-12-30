package com.sistemainventario.productos.aplicacion.casodeuso;

import com.sistemainventario.productos.aplicacion.puerto.entrada.ConsultarProductos;
import com.sistemainventario.productos.aplicacion.puerto.salida.LectorProductos;
import com.sistemainventario.productos.aplicacion.puerto.salida.ProveedorTasas;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioHistorialPrecios;
import com.sistemainventario.productos.aplicacion.puerto.salida.RepositorioProductos;
import com.sistemainventario.productos.aplicacion.resultado.HistorialConsultado;
import com.sistemainventario.productos.aplicacion.resultado.Pagina;
import com.sistemainventario.productos.aplicacion.resultado.PrecioConsultado;
import com.sistemainventario.productos.aplicacion.resultado.ProductoConsultado;
import com.sistemainventario.productos.dominio.excepcion.ProductoNoEncontradoException;
import com.sistemainventario.productos.dominio.excepcion.ValidacionException;
import com.sistemainventario.productos.dominio.modelo.Dinero;
import com.sistemainventario.productos.dominio.modelo.TablaTasas;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

/** Consultas con conversión de moneda opcional. La conversión se hace al responder: la caché guarda originales. */
public final class ConsultarProductosCasoDeUso implements ConsultarProductos {

    public static final int TAMANO_MAXIMO = 100;

    private final LectorProductos lector;
    private final RepositorioProductos productos;
    private final RepositorioHistorialPrecios historial;
    private final ProveedorTasas tasas;

    public ConsultarProductosCasoDeUso(
            LectorProductos lector,
            RepositorioProductos productos,
            RepositorioHistorialPrecios historial,
            ProveedorTasas tasas) {
        this.lector = Objects.requireNonNull(lector);
        this.productos = Objects.requireNonNull(productos);
        this.historial = Objects.requireNonNull(historial);
        this.tasas = Objects.requireNonNull(tasas);
    }

    @Override
    public Pagina<ProductoConsultado> listar(String categoria, String moneda, int pagina, int tamano) {
        if (pagina < 0) {
            throw new ValidacionException("'pagina' no puede ser negativa");
        }
        if (tamano < 1 || tamano > TAMANO_MAXIMO) {
            throw new ValidacionException("'tamano' debe estar entre 1 y " + TAMANO_MAXIMO);
        }
        var conversion = conversionA(moneda);
        String filtro = categoria == null || categoria.isBlank() ? null : categoria.strip();
        var encontrados = lector.listar(filtro, pagina, tamano);
        var elementos = encontrados.elementos().stream()
                .map(p -> new ProductoConsultado(p, conversion.apply(p.precio())))
                .toList();
        return new Pagina<>(elementos, pagina, tamano, encontrados.total());
    }

    @Override
    public ProductoConsultado obtener(UUID id, String moneda) {
        var conversion = conversionA(moneda);
        var producto = lector.buscarActivo(id).orElseThrow(() -> new ProductoNoEncontradoException(id));
        return new ProductoConsultado(producto, conversion.apply(producto.precio()));
    }

    @Override
    public List<HistorialConsultado> historialPrecios(UUID id, String moneda) {
        var conversion = conversionA(moneda);
        if (!productos.existe(id)) {
            throw new ProductoNoEncontradoException(id);
        }
        return historial.listar(id).stream()
                .map(h -> new HistorialConsultado(h, conversion.apply(h.precio())))
                .toList();
    }

    /**
     * Valida la moneda de inmediato, pero pide las tasas solo si algún precio las necesita, y una sola vez por
     * consulta: así todos los precios de una respuesta usan la misma tabla.
     */
    private Function<Dinero, PrecioConsultado> conversionA(String moneda) {
        if (moneda == null || moneda.isBlank()) {
            return precio -> new PrecioConsultado(precio, precio, null);
        }
        String destino = Dinero.monedaValida(moneda.strip().toUpperCase(Locale.ROOT));
        TablaTasas[] tabla = new TablaTasas[1];
        return precio -> {
            if (precio.moneda().equals(destino)) {
                return new PrecioConsultado(precio, precio, null);
            }
            if (tabla[0] == null) {
                tabla[0] = tasas.obtener();
            }
            return new PrecioConsultado(tabla[0].convertir(precio, destino), precio, tabla[0].actualizadaEn());
        };
    }
}
