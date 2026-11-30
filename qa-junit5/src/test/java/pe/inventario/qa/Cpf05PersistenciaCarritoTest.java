package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class Cpf05PersistenciaCarritoTest extends UiBaseTest {

    @Test
    @DisplayName("CPF-05: Persistencia del carrito al cambiar de pestaña")
    void persistenciaCarritoAlCambiarPestana() throws Exception {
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
        assertTrue(textoPagina().contains("QA P002"),
                "Debe mostrar P002 en el carrito antes de cambiar de pestaña");

        driver.get(FRONT + "/empleado/dashboard");
        pause();
        driver.get(FRONT + "/empleado/ventas");
        pause();

        assertTrue(textoPagina().contains("QA P002"),
                "Debe conservar P002 y las 4 unidades en el carrito al volver");
    }
}