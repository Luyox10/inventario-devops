package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WindowType;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-05: Persistencia del carrito al cambiar de pestaña.
 * Pasos: agregar P002 x4 al carrito, cambiar de pestaña del navegador
 * y volver. Esperado: el carrito conserva el producto y la cantidad.
 */
class Cpf05PersistenciaCarritoTest extends UiBaseTest {

    private static final String EMPLEADO_EMAIL = "empleado@inventario.com";
    private static final String EMPLEADO_PASSWORD = "123456";

    private long ventasBaseline;

    @BeforeEach
    void fixtures() throws Exception {
        Db.upsertProducto(db, "QA-P002", "QA P002", "10.00", 30, 1);
        ventasBaseline = Db.maxVentaId(db);
    }

    @AfterEach
    void limpiar() throws Exception {
        Db.deleteVentasDesde(db, ventasBaseline);
    }

    @Test
    @DisplayName("CPF-05: persistencia del carrito al cambiar de pestaña (P002, cantidad 4)")
    void cpf05_persistenciaCarritoAlCambiarPestana() {
        asegurarSesionVentas();

        buscarProductoEnVentas("QA P002");
        assertTrue(seleccionarDelAutocomplete("QA P002"));
        ingresarCantidad("4");
        clickAgregarAlCarrito();
        pause();
        assertTrue(textoPagina().contains("QA P002"),
                "P002 debe aparecer en el carrito antes de cambiar de pestaña");

        // Cambiar de pestaña del navegador (nueva pestaña) y volver
        String pestanaPrincipal = driver.getWindowHandle();
        driver.switchTo().newWindow(WindowType.TAB);
        pause();
        driver.switchTo().window(pestanaPrincipal);
        pause();

        assertTrue(textoPagina().contains("QA P002"),
                "El producto P002 debe conservarse en el carrito al volver");
        assertTrue(textoPagina().contains("TOTAL A COBRAR"),
                "El total del carrito debe seguir visible tras volver");

        // Cerrar la pestaña extra para dejar el navegador limpio
        for (String handle : driver.getWindowHandles()) {
            if (!handle.equals(pestanaPrincipal)) {
                driver.switchTo().window(handle);
                driver.close();
            }
        }
        driver.switchTo().window(pestanaPrincipal);
        System.out.println("[CPF-05] === PASS === carrito conservado tras cambiar de pestaña");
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
