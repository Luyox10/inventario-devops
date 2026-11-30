package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-04: Descuento exitoso tras confirmar venta (P004: stock 50 -> 45).
 * Pasos: seleccionar P004, cantidad 5, confirmar el cobro y verificar
 * el descuento en inventario y el registro de la venta.
 * Esperado: venta procesada con éxito y stock 50 -> 45.
 */
class Cpf04DescuentoTrasConfirmarTest extends UiBaseTest {

    private static final String EMPLEADO_EMAIL = "empleado@inventario.com";
    private static final String EMPLEADO_PASSWORD = "123456";

    private int p4;
    private long ventasBaseline;

    @BeforeEach
    void fixtures() throws Exception {
        p4 = Db.upsertProducto(db, "QA-P004", "QA P004", "10.00", 50, 1);
        ventasBaseline = Db.maxVentaId(db);
    }

    @AfterEach
    void limpiar() throws Exception {
        Db.deleteVentasDesde(db, ventasBaseline);
    }

    @Test
    @DisplayName("CPF-04: descuento exitoso tras confirmar venta (P004: 50 -> 45)")
    void cpf04_descuentoStockTrasConfirmar() throws Exception {
        asegurarSesionVentas();
        assertEquals(50, Db.stock(db, p4), "Precondición: stock inicial de P004 = 50");

        buscarProductoEnVentas("QA P004");
        assertTrue(seleccionarDelAutocomplete("QA P004"));
        ingresarCantidad("5");
        clickAgregarAlCarrito();

        click(By.xpath("//button[@type='submit' and contains(.,'Finalizar y Cobrar')]"));
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//*[contains(.,'Venta registrada exitosamente')]")));
        pause();

        assertTrue(textoPagina().contains("Venta registrada exitosamente"),
                "Debe verse la notificación de venta exitosa");
        assertEquals(45, Db.stock(db, p4),
                "El inventario debe descontar exactamente 5 unidades (50 -> 45)");
        assertTrue(Db.maxVentaId(db) > ventasBaseline,
                "Debe registrarse una venta nueva en la base de datos");
        System.out.println("[CPF-04] === PASS === venta confirmada, stock P004: 50 -> 45");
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
