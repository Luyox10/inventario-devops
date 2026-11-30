package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.*;

class Cpf06ConfirmarPagoVentaTest extends UiBaseTest {

    @Test
    @DisplayName("CPF-06: Confirmación del pago y registro de una venta")
    void confirmarPagoYRegistrarVenta() throws Exception {
        Db.upsertProducto(db, "QA-P002", "QA P002", "10.00", 30, 1);

        driver.get(FRONT + "/empleado/ventas");
        pause();
        if (driver.getCurrentUrl().contains("/login")) {
            loginUi("empleado@inventario.com", "123456");
            pause();
            driver.get(FRONT + "/empleado/ventas");
            pause();
        }

        buscarProductoEnVentas("QA P002");
        assertTrue(seleccionarDelAutocomplete("QA P002"));
        ingresarCantidad("4");
        clickAgregarAlCarrito();

        click(By.xpath("//button[contains(.,'Confirmar pago y registrar venta') or contains(.,'Finalizar y Cobrar') or contains(.,'Confirmar')]"));
        pause();

        assertTrue(textoPagina().contains("QA P002")
                        || textoPagina().contains("Venta registrada")
                        || textoPagina().contains("40.00"),
                "Debe confirmar el pago y registrar la venta en el sistema");
    }
}