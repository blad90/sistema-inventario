package com.sistemainventario.inventario.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sistemainventario.inventario.dominio.excepcion.ValidacionException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProductoInventarioTest {

    private static final UUID ID = UUID.randomUUID();

    @Test
    @DisplayName("Un producto nuevo está activo y con stock cero")
    void productoNuevo() {
        var p = ProductoInventario.nuevo(ID, "TEC-1", "Teclado", "Periféricos", 0);

        assertThat(p.activo()).isTrue();
        assertThat(p.stockActual()).isZero();
        assertThat(p.versionProducto()).isZero();
    }

    @Test
    @DisplayName("Solo acepta versiones estrictamente posteriores")
    void aceptaVersion() {
        var p = new ProductoInventario(ID, "TEC-1", "Teclado", "Periféricos", true, 3, 0);

        assertThat(p.aceptaVersion(4)).isTrue();
        assertThat(p.aceptaVersion(3)).isFalse();
        assertThat(p.aceptaVersion(2)).isFalse();
    }

    @Test
    @DisplayName("Actualizar el catálogo conserva el stock y el estado activo")
    void conDatosDeCatalogoConservaStock() {
        var p = new ProductoInventario(ID, "TEC-1", "Teclado", "Periféricos", true, 0, 50);

        var actualizado = p.conDatosDeCatalogo("TEC-1B", "Teclado 75%", "Accesorios", 1);

        assertThat(actualizado.stockActual()).isEqualTo(50);
        assertThat(actualizado.activo()).isTrue();
        assertThat(actualizado.nombre()).isEqualTo("Teclado 75%");
        assertThat(actualizado.versionProducto()).isEqualTo(1);
    }

    @Test
    @DisplayName("Desactivar conserva stock y datos, y avanza la versión")
    void desactivar() {
        var p = new ProductoInventario(ID, "TEC-1", "Teclado", "Periféricos", true, 0, 7);

        var inactivo = p.desactivar(2);

        assertThat(inactivo.activo()).isFalse();
        assertThat(inactivo.stockActual()).isEqualTo(7);
        assertThat(inactivo.sku()).isEqualTo("TEC-1");
        assertThat(inactivo.versionProducto()).isEqualTo(2);
    }

    @Test
    @DisplayName("Aplicar una versión no posterior es un error de programación")
    void versionNoPosterior() {
        var p = new ProductoInventario(ID, "TEC-1", "Teclado", "Periféricos", true, 3, 0);

        assertThatThrownBy(() -> p.desactivar(3)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> p.conDatosDeCatalogo("a", "b", "c", 1)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Rechaza datos inválidos")
    void invariantes() {
        assertThatThrownBy(() -> ProductoInventario.nuevo(null, "S", "N", "C", 0))
                .isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> ProductoInventario.nuevo(ID, " ", "N", "C", 0))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("sku");
        assertThatThrownBy(() -> ProductoInventario.nuevo(ID, "S", "N".repeat(201), "C", 0))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("200");
        assertThatThrownBy(() -> ProductoInventario.nuevo(ID, "S", "N", "C", -1))
                .isInstanceOf(ValidacionException.class);
        assertThatThrownBy(() -> new ProductoInventario(ID, "S", "N", "C", true, 0, -1))
                .isInstanceOf(ValidacionException.class).hasMessageContaining("stockActual");
    }
}
