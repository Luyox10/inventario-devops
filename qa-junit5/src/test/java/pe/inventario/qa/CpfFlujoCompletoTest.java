package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FLUJO COMPLETO CPF-01 -> CPF-06: un solo recorrido continuo del bot en un
 * mismo navegador y sesión, desde el login hasta la venta exitosa.
 *
 * La consola muestra el avance por caso a medida que el bot avanza:
 *  CPF-01: inicio de sesión con credenciales válidas.
 *  CPF-02: selección del producto activo P001 (Gaseosa 3L).
 *  CPF-03: cálculo del total (3 x S/ 10.50 = S/ 31.50).
 *  CPF-04: cobro confirmado, venta registrada y stock descontado (20 -> 17).
 *  CPF-06: verificación de la venta registrada con su total.
 *
 * CPF-05 (defecto documentado del carrito), CPF-07 (carrito vacío) y CPF-08
 * (cantidad > stock) no forman parte del flujo de venta exitosa.
 */
class CpfFlujoCompletoTest extends UiBaseTest {

    private int p1;
    private long ventasBaseline;
    private final List<String> tramos = new ArrayList<>();
    private boolean allOk = true;

    @BeforeEach
    void fixtures() throws Exception {
        p1 = Db.upsertProducto(db, "QA-P001", "Gaseosa 3L", "10.50", 20, 1);
        ventasBaseline = Db.maxVentaId(db);
    }

    @AfterEach
    void limpiar() throws Exception {
        Db.deleteVentasDesde(db, ventasBaseline);
    }

    /** Imprime un tramo del recorrido: "CPF-XX: accion -> resultado [OK|FALLA]". */
    private void tramo(String caso, String accion, String obtenido, boolean ok) {
        String linea = String.format("%-7s %s -> %s   [%s]",
                caso + ":", accion, obtenido, ok ? "OK" : "FALLA");
        tramos.add(linea);
        System.out.println(linea);
        System.out.println("   v");
        if (!ok) allOk = false;
    }

    @Test
    @DisplayName("FLUJO COMPLETO: CPF-01 a CPF-06 - login hasta venta exitosa en un solo recorrido")
    void flujoCompletoLoginHastaVentaExitosa() throws Exception {
        tramos.clear();
        allOk = true;
        System.out.println("[FLUJO] === INICIO FLUJO COMPLETO CPF-01 -> CPF-06 ===");
        System.out.println("[FLUJO] Trabajador: " + TRABAJADORA_EMAIL);

        // ================= CPF-01: INICIO DE SESIÓN =================
        driver.get(FRONT + "/login");
        pause();
        escribir(By.cssSelector("input[type='email']"), TRABAJADORA_EMAIL);
        escribir(By.cssSelector("input[type='password']"), TRABAJADORA_PASSWORD);
        click(By.xpath("//button[@type='submit' and contains(.,'Ingresar')]"));
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/login")));
        pause();
        String url = driver.getCurrentUrl();
        String pagina = textoPagina();
        boolean loginOk = url.contains("/empleado")
                && (pagina.contains("Sesión activa")
                    || pagina.contains("Ventas")
                    || pagina.contains("Panel"));
        tramo("CPF-01", "login " + TRABAJADORA_EMAIL,
                loginOk ? "dashboard (" + url + ")" : "sin redirección (" + url + ")",
                loginOk);

        // ================= CPF-02 + CPF-03: SELECCIÓN Y CÁLCULO =================
        driver.get(FRONT + "/empleado/ventas");
        pause();
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//h2[contains(.,'Registro de Ventas')]")));
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("input[placeholder*='Buscar por SKU o nombre']")));

        buscarProductoEnVentas("Gaseosa");
        boolean seleccionado = seleccionarDelAutocomplete("Gaseosa 3L");
        tramo("CPF-02", "módulo ventas -> selecciona 'Gaseosa 3L'",
                seleccionado ? "P001 agregado al carrito" : "no se pudo seleccionar",
                seleccionado);

        ingresarCantidad("3");
        pause();
        boolean calculoOk = textoPagina().contains("31.50");
        tramo("CPF-03", "cantidad 3 -> cálculo del total",
                calculoOk ? "S/ 31.50 (3 x S/ 10.50)" : "total incorrecto",
                calculoOk);

        clickAgregarAlCarrito();
        pause();
        String carrito = textoPagina();
        boolean enCarrito = carrito.contains("Gaseosa 3L") && carrito.contains("31.50");
        if (!enCarrito) {
            tramo("CPF-02", "verificación del detalle",
                    "carrito incompleto", false);
        }

        // ================= CPF-04: COBRO Y DESCUENTO =================
        int stockAntes = Db.stock(db, p1);
        click(By.xpath("//button[@type='submit' and contains(.,'Finalizar y Cobrar')]"));
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//*[contains(.,'Venta registrada exitosamente')]")));
        pause();
        boolean ventaOk = textoPagina().contains("Venta registrada exitosamente");
        tramo("CPF-04", "'Finalizar y Cobrar' -> venta registrada",
                ventaOk ? "'Venta registrada exitosamente'"
                        : "sin confirmación visible",
                ventaOk);

        int stockDespues = Db.stock(db, p1);
        long ventaId = Db.maxVentaId(db);
        boolean stockOk = stockDespues == 17;
        tramo("CPF-04", "inventario revisado",
                "stock P001 " + stockAntes + " -> " + stockDespues
                        + " (venta #" + ventaId + ")",
                stockOk);

        // ================= CPF-06: VENTA REGISTRADA =================
        BigDecimal total = ventaId > ventasBaseline ? Db.ventaTotal(db, ventaId) : null;
        boolean registrada = ventaId > ventasBaseline
                && total != null && new BigDecimal("31.50").compareTo(total) == 0;
        tramo("CPF-06", "venta verificada en registro",
                registrada ? "venta #" + ventaId + " por S/ " + total
                        : "venta no registrada o total incorrecto",
                registrada);

        // ================= RESULTADO DEL FLUJO =================
        System.out.println("=== RESULTADO: FLUJO COMPLETO LOGIN -> VENTA EXITOSA "
                + (allOk ? "=== PASS" : "=== FAIL") + " ===");
        System.out.println("[FLUJO] venta #" + ventaId + " registrada por S/ " + total
                + ", stock P001 " + stockAntes + " -> " + stockDespues + ".");
        System.out.println("[FLUJO] === FIN FLUJO COMPLETO CPF-01 -> CPF-06 ===");

        assertTrue(allOk,
                "FLUJO CPF-01->06 " + (allOk ? "PASS" : "FAIL") + "\n"
                        + String.join("\n", tramos));
    }
}
