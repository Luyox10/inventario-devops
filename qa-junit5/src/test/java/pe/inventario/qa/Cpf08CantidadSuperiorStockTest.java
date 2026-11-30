package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-08: Cantidad superior al stock disponible (P002: stock 30, intento 31).
 * Pasos: seleccionar P002, ingresar cantidad 31 y agregar al carrito.
 * Esperado: el sistema muestra alerta de stock insuficiente, no agrega el
 * producto y el stock permanece en 30.
 */
class Cpf08CantidadSuperiorStockTest extends UiBaseTest {

    private static final String EMPLEADO_EMAIL = "empleado@inventario.com";
    private static final String EMPLEADO_PASSWORD = "123456";

    private int p2;
    private long ventasBaseline;

    @BeforeEach
    void fixtures() throws Exception {
        p2 = Db.upsertProducto(db, "QA-P002", "QA P002", "10.00", 30, 1);
        ventasBaseline = Db.maxVentaId(db);
    }

    @AfterEach
    void limpiar() throws Exception {
        Db.deleteVentasDesde(db, ventasBaseline);
    }

    @Test
    @DisplayName("CPF-08: rechazo de cantidad superior al stock disponible (P002: 31 > 30)")
    void cpf08_cantidadSuperiorStockRechazada() throws Exception {
        asegurarSesionVentas();
        assertEquals(30, Db.stock(db, p2), "Precondición: stock de P002 = 30");

        buscarProductoEnVentas("QA P002");
        assertTrue(seleccionarDelAutocomplete("QA P002"));
        ingresarCantidad("31");
        clickAgregarAlCarrito();
        pause();

        assertTrue(textoPagina().contains("Stock insuficiente"),
                "Debe mostrarse la alerta 'Stock insuficiente'");
        assertFalse(textoPagina().contains("TOTAL A COBRAR"),
                "El producto no debe agregarse al carrito");
        assertEquals(30, Db.stock(db, p2),
                "El stock de P002 debe mantenerse intacto en 30");
        System.out.println("[CPF-08] === PASS === cantidad 31 > stock 30 rechazada");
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
