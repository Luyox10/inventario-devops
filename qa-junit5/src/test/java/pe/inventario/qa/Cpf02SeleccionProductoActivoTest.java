package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-02: Selección exitosa de producto activo (P001 / Gaseosa 3L).
 * Pasos: login como empleado, buscar el producto en el autocomplete,
 * seleccionarlo, indicar cantidad y agregarlo al carrito.
 * Esperado: el producto queda incorporado al detalle de la venta.
 */
class Cpf02SeleccionProductoActivoTest extends UiBaseTest {

    private static final String EMPLEADO_EMAIL = "empleado@inventario.com";
    private static final String EMPLEADO_PASSWORD = "123456";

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
        asegurarSesionVentas();

        buscarProductoEnVentas("Gaseosa");
        assertTrue(seleccionarDelAutocomplete("Gaseosa 3L"),
                "El producto activo P001 debe aparecer como opción del autocomplete");
        ingresarCantidad("1");
        clickAgregarAlCarrito();
        pause();

        assertTrue(textoPagina().contains("Gaseosa 3L"),
                "El producto P001 debe quedar incorporado en el carrito");
        assertTrue(textoPagina().contains("TOTAL A COBRAR"),
                "Debe mostrarse el total del carrito");
        System.out.println("[CPF-02] === PASS === P001 incorporado al carrito");
    }

    private void asegurarSesionVentas() {
        driver.get(FRONT + "/empleado/ventas");
        pause();
        if (driver.getCurrentUrl().contains("/login")) {
            loginUi(EMPLEADO_EMAIL, EMPLEADO_PASSWORD);
            irAVentasEmpleado();
        } else {
            wait.until(ExpectedConditions.presenceOfElementLocated(
                    By.xpath("//h2[contains(.,'Registro de Ventas')]")));
        }
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("input[placeholder*='Buscar por SKU o nombre']")));
        pause();
    }
}
