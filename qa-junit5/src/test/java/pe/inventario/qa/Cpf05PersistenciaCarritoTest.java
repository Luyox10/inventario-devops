package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-05 (RF-05): Persistencia del carrito al cambiar de pestaña o módulo.
 *
 * DEFECTO CONOCIDO: el resultado documentado del caso es FAIL — el producto
 * desaparece del carrito al cambiar de módulo. El estado del carrito vive en
 * memoria de la SPA (useState en VentasPage); al navegar a otro módulo el
 * componente se desmonta y la operación pendiente se pierde.
 *
 * Este test ejercita el cambio de MÓDULO (Ventas -> Dashboard -> Ventas) y
 * verifica la persistencia esperada. FALLA mientras el defecto exista.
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
    @DisplayName("CPF-05: persistencia del carrito al cambiar de módulo (P002, cantidad 4) — defecto conocido FAIL")
    void cpf05_persistenciaCarritoAlCambiarDeModulo() {
        asegurarSesionVentas();

        // Pasos 2-4: buscar, seleccionar P002 y agregar 4 unidades al carrito
        buscarProductoEnVentas("QA P002");
        assertTrue(seleccionarDelAutocomplete("QA P002"));
        ingresarCantidad("4");
        clickAgregarAlCarrito();
        pause();
        assertTrue(textoPagina().contains("QA P002"),
                "P002 debe aparecer en el carrito antes de cambiar de módulo");
        assertTrue(textoPagina().contains("TOTAL A COBRAR"),
                "Debe mostrarse el total del carrito (4 x S/ 10.00 = S/ 40.00)");

        // Pasos 5-6: cambiar a otro módulo del sistema y regresar a Ventas
        driver.get(FRONT + "/empleado/dashboard");
        pause();
        irAVentasEmpleado();
        pause();

        // Paso 7: verificar si el producto continúa en el carrito.
        // Resultado esperado del caso: el sistema DEBE conservarlo.
        // Resultado real documentado: el producto desaparece -> FAIL.
        String pagina = textoPagina();
        boolean conservaProducto = pagina.contains("QA P002")
                && pagina.contains("TOTAL A COBRAR");

        if (conservaProducto) {
            System.out.println("[CPF-05] === PASS === carrito conservado tras cambiar de módulo");
        } else {
            System.out.println("[CPF-05] === FAIL (defecto conocido) === el producto P002"
                    + " desapareció del carrito al cambiar de módulo; la operación"
                    + " pendiente no se conserva");
        }

        assertTrue(conservaProducto,
                "CPF-05 FAIL: el producto P002 y sus 4 unidades deben conservarse"
                        + " en el carrito al cambiar de módulo (defecto conocido:"
                        + " el carrito se pierde al desmontar la vista)");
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
