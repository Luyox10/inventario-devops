package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.*;

class Cpf07CarritoVacioTest extends UiBaseTest {

    @Test
    @DisplayName("CPF-07: Validación del registro de una venta con el carrito vacío")
    void validarRegistroVentaConCarritoVacio() {
        driver.get(FRONT + "/empleado/ventas");
        pause();
        if (driver.getCurrentUrl().contains("/login")) {
            loginUi("empleado@inventario.com", "123456");
            pause();
            driver.get(FRONT + "/empleado/ventas");
            pause();
        }

        click(By.xpath("//button[contains(.,'Confirmar pago y registrar venta') or contains(.,'Finalizar y Cobrar') or contains(.,'Confirmar')]"));
        pause();

        assertTrue(textoPagina().contains("por lo menos un producto")
                        || textoPagina().contains("al menos un producto")
                        || textoPagina().contains("carrito")
                        || textoPagina().contains("vacío")
                        || textoPagina().contains("vacio"),
                "Debe impedir registrar la venta e indicar que se debe agregar al menos un producto");
    }
}