package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-06: Confirmación del pago y registro de una venta (P002 x4 = S/ 40.00).
 * Pasos: agregar productos al carrito, presionar "Finalizar y Cobrar" y
 * verificar el registro de la venta.
 * Esperado: venta confirmada y registrada con total S/ 40.00.
 */
class Cpf06ConfirmarPagoVentaTest extends UiBaseTest {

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
    @DisplayName("CPF-06: confirmación del pago y registro de una venta (P002 x4 = S/ 40.00)")
    void cpf06_confirmarPagoYRegistrarVenta() throws Exception {
        asegurarSesionVentas();

        buscarProductoEnVentas("QA P002");
        assertTrue(seleccionarDelAutocomplete("QA P002"));
        ingresarCantidad("4");
        clickAgregarAlCarrito();
        pause();

        click(By.xpath("//button[@type='submit' and contains(.,'Finalizar y Cobrar')]"));
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//*[contains(.,'Venta registrada exitosamente')]")));
        pause();
        assertTrue(textoPagina().contains("Venta registrada exitosamente"),
                "Debe mostrarse la confirmación de venta registrada");

        long ventaId = Db.maxVentaId(db);
        assertTrue(ventaId > ventasBaseline,
                "Debe existir una venta nueva registrada en la base de datos");
        BigDecimal total = Db.ventaTotal(db, ventaId);
        assertEquals(0, new BigDecimal("40.00").compareTo(total),
                "El total de la venta debe ser S/ 40.00, obtenido: " + total);
        System.out.println("[CPF-06] === PASS === venta #" + ventaId
                + " registrada con total S/ " + total);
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
