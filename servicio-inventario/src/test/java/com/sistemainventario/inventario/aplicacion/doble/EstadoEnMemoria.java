package com.sistemainventario.inventario.aplicacion.doble;

import com.sistemainventario.inventario.dominio.evento.InventarioAjustado;
import com.sistemainventario.inventario.dominio.modelo.MovimientoInventario;
import com.sistemainventario.inventario.dominio.modelo.ProductoInventario;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** "Base de datos" compartida por todos los dobles: permite simular el rollback de una transacción. */
public final class EstadoEnMemoria {

    public final Map<UUID, ProductoInventario> productos = new LinkedHashMap<>();
    public final List<MovimientoInventario> movimientos = new ArrayList<>();
    public final Set<UUID> eventosProcesados = new LinkedHashSet<>();
    public final List<InventarioAjustado> eventosSalientes = new ArrayList<>();
    public boolean transaccionActiva;

    record Instantanea(
            Map<UUID, ProductoInventario> productos,
            List<MovimientoInventario> movimientos,
            Set<UUID> eventosProcesados,
            List<InventarioAjustado> eventosSalientes) {
    }

    Instantanea instantanea() {
        return new Instantanea(
                new LinkedHashMap<>(productos),
                new ArrayList<>(movimientos),
                new LinkedHashSet<>(eventosProcesados),
                new ArrayList<>(eventosSalientes));
    }

    void restaurar(Instantanea i) {
        productos.clear();
        productos.putAll(i.productos());
        movimientos.clear();
        movimientos.addAll(i.movimientos());
        eventosProcesados.clear();
        eventosProcesados.addAll(i.eventosProcesados());
        eventosSalientes.clear();
        eventosSalientes.addAll(i.eventosSalientes());
    }
}
