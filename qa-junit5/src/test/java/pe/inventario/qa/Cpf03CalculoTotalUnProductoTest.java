package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-03: Cálculo correcto del total para un solo producto (P001 x 3 = S/ 31.50).
 * Pasos: seleccionar producto activo, ingresar cantidad 3 y verificar
 * subtotal/total calculado por el sistema.
 * Esperado: subtotal y total de S/ 31.50 (3 x S/ 10.50).
 */
class Cpf03CalculoTotalUnProductoTest extends UiBaseTest {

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
    @DisplayName("CPF-03: cálculo correcto del total para un solo producto (S/ 10.50 x 3 = S/ 31.50)")
    void cpf03_calculoTotalUnProducto() {
        asegurarSesionVentas();

        buscarProductoEnVentas("Gaseosa");
        assertTrue(seleccionarDelAutocomplete("Gaseosa 3L"));
        ingresarCantidad("3");
        pause();

        assertTrue(textoPagina().contains("31.50"),
                "El preview debe mostrar SUBTOTAL de S/ 31.50 (3 x S/ 10.50)");

        clickAgregarAlCarrito();
        pause();
        assertTrue(textoPagina().contains("TOTAL A COBRAR"),
                "Debe mostrarse el total del carrito");
        assertTrue(textoPagina().contains("31.50"),
                "El TOTAL A COBRAR debe ser S/ 31.50");
        System.out.println("[CPF-03] === PASS === total calculado S/ 31.50");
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
