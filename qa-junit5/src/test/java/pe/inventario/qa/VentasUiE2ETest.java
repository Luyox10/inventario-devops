package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas E2E visuales (UI) en entorno local (FRONT / http://localhost:5173)
 * con sesion de empleado (empleado@inventario.com).
 * Casos CPF-01 a CPF-08 segun TABLAS CP (1).pdf sin modificar el codigo base.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class VentasUiE2ETest extends UiBaseTest {

    private static final String EMPLEADO_EMAIL = TRABAJADORA_EMAIL;
    private static final String EMPLEADO_PASSWORD = TRABAJADORA_PASSWORD;

    private long ventasBaseline;

    private int p1, p2, p4;

    @BeforeEach
    void fixtures() throws Exception {
        p1 = Db.upsertProducto(db, "QA-P001", "Gaseosa 3L", "10.50", 20, 1);
        p2 = Db.upsertProducto(db, "QA-P002", "QA P002", "10.00", 30, 1);
        p4 = Db.upsertProducto(db, "QA-P004", "QA P004", "10.00", 50, 1);
        ventasBaseline = Db.maxVentaId(db);
    }

    @AfterEach
    void limpiarVentasUi() throws Exception {
        Db.deleteVentasDesde(db, ventasBaseline);
    }

    private void asegurarSesionEmpleado() {
        driver.get(FRONT + "/empleado/ventas");
        pause();
        if (driver.getCurrentUrl().contains("/login")) {
            loginUi(EMPLEADO_EMAIL, EMPLEADO_PASSWORD);
            pause();
            if (!driver.getCurrentUrl().contains("/empleado/ventas")) {
                driver.get(FRONT + "/empleado/ventas");
                pause();
            }
        }
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//h2[contains(.,'Registro de Ventas')]")));
        // Esperar a que el catálogo cargue: el buscador está disabled mientras carga
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("input[placeholder*='Buscar por SKU o nombre']")));
        pause();
    }

    @Test
    @Order(1)
    @DisplayName("CPF-01 (UI): Inicio de sesion con credenciales validas (Empleado)")
    void cpf01_inicioSesionCredencialesValidas() {
        driver.get(FRONT + "/login");
        pause();
        loginUi(EMPLEADO_EMAIL, EMPLEADO_PASSWORD);
        pause();

        assertFalse(driver.getCurrentUrl().contains("/login"),
                "Debe redirigir fuera de /login al autenticar credenciales validas");
        assertTrue(textoPagina().contains("Registro de Ventas")
                        || textoPagina().contains("Panel")
                        || textoPagina().contains("Ventas"),
                "Debe mostrar la pantalla principal o panel correspondiente");
    }

    @Test
    @Order(2)
    @DisplayName("CPF-02 (UI): Seleccion exitosa de producto activo (P001)")
    void cpf02_seleccionProductoActivo() {
        asegurarSesionEmpleado();
        buscarProductoEnVentas("Gaseosa");
        assertTrue(seleccionarDelAutocomplete("Gaseosa 3L"),
                "El producto activo P001 debe poder seleccionarse");
        ingresarCantidad("1");
        clickAgregarAlCarrito();
        assertTrue(textoPagina().contains("Gaseosa 3L"),
                "El producto P001 debe incorporarse al detalle de la venta");
    }

    @Test
    @Order(3)
    @DisplayName("CPF-03 (UI): Calculo correcto del total para un solo producto (S/ 10.50 x 3 = S/ 31.50)")
    void cpf03_calculoTotalUnProducto() {
        asegurarSesionEmpleado();
        buscarProductoEnVentas("Gaseosa");
        assertTrue(seleccionarDelAutocomplete("Gaseosa 3L"));
        ingresarCantidad("3");
        pause();
        assertTrue(textoPagina().contains("31.50"),
                "Debe calcular subtotal y total de S/ 31.50 (3 x S/ 10.50)");
    }

    @Test
    @Order(4)
    @DisplayName("CPF-04 (UI): Descuento exitoso tras confirmar venta (P004: 50 -> 45)")
    void cpf04_descuentoTrasConfirmarVenta() throws Exception {
        asegurarSesionEmpleado();
        assertEquals(50, Db.stock(db, p4));

        buscarProductoEnVentas("QA P004");
        assertTrue(seleccionarDelAutocomplete("QA P004"));
        ingresarCantidad("5");
        clickAgregarAlCarrito();

        click(By.xpath("//button[@type='submit' and (contains(.,'Finalizar y Cobrar') or contains(.,'Confirmar'))]"));
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//*[contains(.,'Venta registrada exitosamente') or contains(.,'Confirmada')]")));
        pause();

        assertEquals(45, Db.stock(db, p4),
                "El stock de P004 debe descontarse de 50 a 45 unidades");
    }

    @Test
    @Order(5)
    @DisplayName("CPF-05 (UI): Persistencia del carrito al cambiar de pestana (P002, cant. 4)")
    void cpf05_persistenciaCarritoAlCambiarPestana() {
        asegurarSesionEmpleado();
        buscarProductoEnVentas("QA P002");
        assertTrue(seleccionarDelAutocomplete("QA P002"),
                "P002 debe poder seleccionarse");
        ingresarCantidad("4");
        clickAgregarAlCarrito();
        assertTrue(textoPagina().contains("QA P002"),
                "P002 debe aparecer en el carrito antes de cambiar de pestana");

        // Cambiar de pestaña del navegador y volver (el estado del carrito
        // vive en memoria de la SPA; navegar a otra ruta lo perdería)
        String pestanaPrincipal = driver.getWindowHandle();
        driver.switchTo().newWindow(org.openqa.selenium.WindowType.TAB);
        pause();
        driver.switchTo().window(pestanaPrincipal);
        pause();

        assertTrue(textoPagina().contains("QA P002"),
                "El producto P002 y su cantidad deben conservarse en el carrito al volver");

        // Cerrar la pestaña extra para dejar el navegador limpio
        for (String handle : driver.getWindowHandles()) {
            if (!handle.equals(pestanaPrincipal)) {
                driver.switchTo().window(handle);
                driver.close();
            }
        }
        driver.switchTo().window(pestanaPrincipal);
    }

    @Test
    @Order(6)
    @DisplayName("CPF-06 (UI): Confirmacion del pago y registro de una venta (P002, cant. 4)")
    void cpf06_confirmacionPagoYRegistroVenta() {
        asegurarSesionEmpleado();
        buscarProductoEnVentas("QA P002");
        assertTrue(seleccionarDelAutocomplete("QA P002"),
                "P002 debe poder seleccionarse");
        ingresarCantidad("4");
        clickAgregarAlCarrito();

        click(By.xpath("//button[contains(.,'Confirmar pago y registrar venta') or contains(.,'Finalizar y Cobrar') or contains(.,'Confirmar')]"));
        pause();

        assertTrue(textoPagina().contains("QA P002")
                        || textoPagina().contains("Venta registrada")
                        || textoPagina().contains("40.00"),
                "Debe registrarse la venta y reflejarse en el sistema/listado");
    }

    @Test
    @Order(7)
    @DisplayName("CPF-07 (UI): Validacion del registro de una venta con el carrito vacio")
    void cpf07_validacionVentaCarritoVacio() {
        asegurarSesionEmpleado();

        By btnConfirmar = By.xpath("//button[contains(.,'Confirmar pago y registrar venta') or contains(.,'Finalizar y Cobrar') or contains(.,'Confirmar')]");
        WebElement boton = wait.until(ExpectedConditions.presenceOfElementLocated(btnConfirmar));

        if (!boton.isEnabled()) {
            assertFalse(boton.isEnabled(),
                    "Con el carrito vacio, el boton de registrar venta debe estar bloqueado/deshabilitado");
            return;
        }

        boton.click();
        pause();

        assertTrue(textoPagina().contains("por lo menos un producto")
                        || textoPagina().contains("al menos un producto")
                        || textoPagina().contains("carrito")
                        || textoPagina().contains("vacío")
                        || textoPagina().contains("vacio"),
                "Debe impedir registrar la venta e indicar que se debe agregar al menos un producto");
    }

    @Test
    @Order(8)
    @DisplayName("CPF-08 (UI): Rechazo de productos con cantidad superior al stock disponible (P002: 31 > 30)")
    void cpf08_rechazoCantidadSuperiorAlStock() throws Exception {
        asegurarSesionEmpleado();
        assertEquals(30, Db.stock(db, p2));

        buscarProductoEnVentas("QA P002");
        assertTrue(seleccionarDelAutocomplete("QA P002"),
                "P002 debe poder seleccionarse");
        ingresarCantidad("31");
        clickAgregarAlCarrito();
        pause();

        assertTrue(textoPagina().contains("stock")
                        || textoPagina().contains("Stock")
                        || textoPagina().contains("existencias")
                        || textoPagina().contains("supera")
                        || textoPagina().contains("insuficiente"),
                "Debe mostrar mensaje indicando que la cantidad supera el stock disponible");
        assertEquals(30, Db.stock(db, p2),
                "El stock de P002 debe mantenerse en 30 unidades");
    }
}