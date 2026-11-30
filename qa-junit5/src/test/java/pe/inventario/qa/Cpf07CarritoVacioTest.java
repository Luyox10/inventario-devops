package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-07 (RF-07): Validación del registro de una venta con el carrito vacío.
 *
 * Ejecutado con la trabajadora real: luciana.emp@inventario.com / luciana123.
 * El test recorre los pasos del caso de prueba, compara el resultado obtenido
 * contra el esperado y reporta PASS/FAIL por paso.
 *
 * Pasos del caso:
 *  1. Ingresar al módulo de registro de ventas.
 *  2. No seleccionar ni agregar productos al carrito.
 *  3. Verificar que el carrito se encuentre vacío.
 *  4. Presionar el botón «Confirmar pago y registrar venta» si está habilitado.
 *  5. Comprobar el mensaje mostrado por el sistema.
 *  6. Verificar que no se haya registrado ninguna venta.
 *
 * Resultado esperado: el sistema impide registrar la venta, muestra un mensaje
 * indicando que se debe agregar por lo menos un producto al carrito y no se
 * genera ninguna venta sin productos.
 */
class Cpf07CarritoVacioTest extends UiBaseTest {

    private static final String EMAIL = "luciana.emp@inventario.com";
    private static final String PASSWORD = "luciana123";

    private final List<String> reporte = new ArrayList<>();

    private void paso(String descripcion, boolean ok, String obtenido) {
        String linea = String.format("  [%s] %s -> obtenido: %s",
                ok ? "OK" : "FALLA", descripcion, obtenido);
        reporte.add(linea);
        System.out.println("[CPF-07]" + linea);
    }

    @Test
    @DisplayName("CPF-07: carrito vacío no permite registrar venta ni genera operación")
    void cpf07_carritoVacioBloqueado() throws Exception {
        reporte.clear();
        System.out.println("[CPF-07] === INICIO CASO CPF-07 (RF-07) ===");
        System.out.println("[CPF-07] Trabajador: " + EMAIL);

        // Paso 1: ingresar al módulo de registro de ventas con sesión iniciada
        driver.get(FRONT + "/empleado/ventas");
        pause();
        boolean sesionPrevia = !driver.getCurrentUrl().contains("/login");
        if (!sesionPrevia) {
            loginUi(EMAIL, PASSWORD);
            // El login redirige a /empleado/dashboard: volver a Ventas
            irAVentasEmpleado();
        } else {
            irAVentasEmpleado();
        }
        String titulo = driver.findElement(
                By.xpath("//h2[contains(.,'Registro de Ventas')]")).getText();
        paso("Paso 1: ingreso al módulo de registro de ventas",
                titulo.contains("Registro de Ventas"),
                "pantalla '" + titulo + "' visible para " + EMAIL);

        // Paso 2-3: no se agregó nada; verificar que el carrito esté vacío
        String pagina = textoPagina();
        boolean carritoVacio = pagina.contains("Aún no hay productos")
                && !pagina.contains("TOTAL A COBRAR");
        paso("Pasos 2-3: el carrito permanece vacío (0 productos)",
                carritoVacio,
                carritoVacio
                        ? "'Aún no hay productos' y sin 'TOTAL A COBRAR'"
                        : "estado inesperado del carrito");

        // Paso 4: presionar el botón «Confirmar pago y registrar venta»
        // (en la app se llama "Finalizar y Cobrar")
        By botonCobro = By.xpath(
                "//button[@type='submit' and contains(.,'Finalizar y Cobrar')]");
        boolean botonVisible = !driver.findElements(botonCobro).isEmpty();
        long ventasAntes = Db.maxVentaId(db);
        if (botonVisible) {
            WebElement btn = wait.until(ExpectedConditions.elementToBeClickable(botonCobro));
            btn.click();
            pause();
        }
        paso("Paso 4: clic en 'Finalizar y Cobrar' con carrito vacío",
                botonVisible,
                botonVisible
                        ? "botón presionado"
                        : "botón no encontrado en pantalla");

        // Paso 5: comprobar el mensaje mostrado por el sistema
        String mensajeUi = "";
        try {
            WebElement alerta = wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.xpath("//div[contains(text(),'Agrega al menos un producto')]")));
            mensajeUi = alerta.getText();
        } catch (Exception e) {
            mensajeUi = "(sin mensaje visible)";
        }
        boolean mensajeCorrecto = mensajeUi.contains("Agrega al menos un producto");
        paso("Paso 5: mensaje del sistema al intentar registrar",
                mensajeCorrecto,
                "'" + mensajeUi + "'");

        // Respaldo API: el backend también rechaza la venta sin items
        String tokenLuciana = ApiClient.login(EMAIL, PASSWORD);
        ApiClient.ApiResponse res = ApiClient.post("/api/ventas",
                "{\"items\":[]}", tokenLuciana);
        boolean rechazadoApi = res.status() == 400;
        paso("Paso 5b (respaldo API): POST /api/ventas sin items",
                rechazadoApi,
                "HTTP " + res.status());

        // Paso 6: verificar que no se haya registrado ninguna venta
        long ventasDespues = Db.maxVentaId(db);
        boolean sinVenta = ventasDespues == ventasAntes;
        paso("Paso 6: no se registró ninguna venta sin productos",
                sinVenta,
                "ventas antes=" + ventasAntes + ", después=" + ventasDespues);

        // Resultado obtenido vs esperado -> PASS / FAIL
        boolean pass = botonVisible && mensajeCorrecto && rechazadoApi && sinVenta;
        System.out.println("[CPF-07] === RESULTADO OBTENIDO ===");
        System.out.println("[CPF-07] El sistema muestra '" + mensajeUi
                + "', impide registrar la venta y no genera ninguna venta sin productos.");
        System.out.println("[CPF-07] === " + (pass ? "PASS" : "FAIL") + " ===");

        assertTrue(pass,
                "CPF-07 " + (pass ? "PASS" : "FAIL") + "\n" + String.join("\n", reporte));
    }
}
