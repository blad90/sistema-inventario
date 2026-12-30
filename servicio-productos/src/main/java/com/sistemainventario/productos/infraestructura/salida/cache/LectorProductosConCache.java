package com.sistemainventario.productos.infraestructura.salida.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sistemainventario.productos.aplicacion.puerto.salida.InvalidadorCacheProductos;
import com.sistemainventario.productos.aplicacion.puerto.salida.LectorProductos;
import com.sistemainventario.productos.aplicacion.resultado.Pagina;
import com.sistemainventario.productos.dominio.modelo.Producto;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Caché de consultas de productos por GENERACIONES. Todas las claves incluyen el identificador de la generación
 * vigente; invalidar es cambiar ese identificador, y las entradas anteriores quedan inalcanzables y caducan.
 * <p>
 * Ventajas frente a borrar claves: no hay que saber qué páginas y categorías afecta un cambio, y una lectura que
 * se cruza con una escritura guarda su resultado en la generación vieja, donde ya nadie lo lee.
 */
public final class LectorProductosConCache implements LectorProductos, InvalidadorCacheProductos {

    private static final System.Logger LOG = System.getLogger(LectorProductosConCache.class.getName());
    private static final String GENERACION = "productos:generacion";
    private static final Duration TTL_GENERACION = Duration.ofDays(30);

    private final LectorProductos origen;
    private final AlmacenCache almacen;
    private final SerializadorProductos formato;
    private final Duration ttl;

    public LectorProductosConCache(LectorProductos origen, AlmacenCache almacen, ObjectMapper json, Duration ttl) {
        this.origen = origen;
        this.almacen = almacen;
        this.formato = new SerializadorProductos(json);
        this.ttl = ttl;
    }

    @Override
    public Pagina<Producto> listar(String categoria, int pagina, int tamano) {
        // La categoría es texto libre del cliente: en hexadecimal no puede confundirse con el resto de la clave.
        String filtro = categoria == null ? "todas" : "cat-" + HexFormat.of()
                .formatHex(categoria.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        return conCache("lista:" + filtro + ":" + pagina + ":" + tamano,
                () -> Optional.of(origen.listar(categoria, pagina, tamano)),
                formato::leerPagina,
                formato::escribirPagina)
                .orElseThrow();
    }

    @Override
    public Optional<Producto> buscarActivo(UUID id) {
        return conCache("detalle:" + id,
                () -> origen.buscarActivo(id), formato::leerProducto, formato::escribirProducto);
    }

    @Override
    public void invalidar() {
        almacen.guardar(GENERACION, UUID.randomUUID().toString(), TTL_GENERACION);
    }

    /** La generación se lee ANTES de consultar el origen: es lo que hace inofensiva la lectura cruzada. */
    private <T> Optional<T> conCache(
            String sufijo, Supplier<Optional<T>> consulta, Function<String, T> leer, Function<T, String> escribir) {
        String clave = null;
        try {
            clave = "productos:" + generacion() + ":" + sufijo;
            Optional<T> enCache = almacen.leer(clave).map(leer);
            if (enCache.isPresent()) {
                return enCache;
            }
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Caché de productos no disponible al leer", e);
        }
        Optional<T> valor = consulta.get();
        if (clave != null && valor.isPresent()) {
            try {
                almacen.guardar(clave, escribir.apply(valor.get()), ttl);
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Caché de productos no disponible al guardar", e);
            }
        }
        return valor;
    }

    private String generacion() {
        return almacen.leer(GENERACION).orElseGet(() -> {
            String nueva = UUID.randomUUID().toString();
            almacen.guardar(GENERACION, nueva, TTL_GENERACION);
            return nueva;
        });
    }
}
