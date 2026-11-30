package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-02 (RF-02): Selección exitosa de producto activo (P001 / Gaseosa 3L).
 * Esperado: el sistema permite seleccionar P001 y lo incorpora al detalle.
 */
class Cpf02SeleccionProductoActivoTest extends UiBaseTest {

    private long ventasBaseline;

    @BeforeEach
    void fixtures() throws Exception {
        Db.upsertProducto(db, "QA-P001", "Gaseosa 3L", "10.50", 20, 1);
        ventasBaseline = Db.maxVentaId(db);
    }

    @AfterEach
    void limpiar() throws Exception {
        Db.deleteVentasDesde(db, ventasBaseline);
    }

    @Test
    @DisplayName("CPF-02: selección exitosa de producto activo (P001)")
    void cpf02_seleccionProductoActivo() {
        reportePasos.clear();
        System.out.println("[CPF-02] === INICIO CASO CPF-02 (RF-02) ===");
        System.out.println("[CPF-02] Trabajador: " + TRABAJADORA_EMAIL);

        // Pasos 1-2: ingresar al registro de venta y consultar productos
        asegurarVentasTrabajadora();
        pasoCaso("CPF-02", "Pasos 1-2: módulo de ventas con catálogo cargado",
                textoPagina().contains("Registro de Ventas"),
                "pantalla 'Registro de Ventas' visible");

        // Pasos 3-4: ubicar y seleccionar P001
        buscarProductoEnVentas("Gaseosa");
        boolean seleccionado = seleccionarDelAutocomplete("Gaseosa 3L");
        pasoCaso("CPF-02", "Pasos 3-4: P001 localizado y seleccionado",
                seleccionado, "'Gaseosa 3L' elegida del autocomplete");

        ingresarCantidad("1");
        clickAgregarAlCarrito();
        pause();
        String pagina = textoPagina();
        boolean enCarrito = pagina.contains("Gaseosa 3L")
                && pagina.contains("TOTAL A COBRAR");
        pasoCaso("CPF-02", "Verificación: P001 incorporado al detalle de venta",
                enCarrito, enCarrito ? "producto visible en el carrito"
                        : "producto no aparece en el carrito");

        finCaso("CPF-02",
                "El sistema permite seleccionar el producto activo P001 y lo"
                        + " incorpora al detalle de la venta.",
                seleccionado && enCarrito);
    }
}
