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

    @BeforeEach
    void fixtures() throws Exception {
        p1 = Db.upsertProducto(db, "QA-P001", "Gaseosa 3L", "10.50", 20, 1);
        ventasBaseline = Db.maxVentaId(db);
    }

    @AfterEach
    void limpiar() throws Exception {
        Db.deleteVentasDesde(db, ventasBaseline);
    }

    @Test
    @DisplayName("FLUJO COMPLETO: CPF-01 a CPF-06 - login hasta venta exitosa en un solo recorrido")
    void flujoCompletoLoginHastaVentaExitosa() throws Exception {
        reportePasos.clear();
        System.out.println("[FLUJO] === INICIO FLUJO COMPLETO CPF-01 -> CPF-06 ===");
        System.out.println("[FLUJO] Trabajador: " + TRABAJADORA_EMAIL);

        // ================= CPF-01: INICIO DE SESIÓN =================
        driver.get(FRONT + "/login");
        pause();
        boolean enLogin = driver.getCurrentUrl().contains("/login");
        pasoCaso("CPF-01", "Paso 1: ingreso a la página de login", enLogin,
                "URL: " + driver.getCurrentUrl());

        escribir(By.cssSelector("input[type='email']"), TRABAJADORA_EMAIL);
        pasoCaso("CPF-01", "Paso 2: correo del trabajador ingresado",
                true, TRABAJADORA_EMAIL);
        escribir(By.cssSelector("input[type='password']"), TRABAJADORA_PASSWORD);
        pasoCaso("CPF-01", "Paso 3: contraseña correcta ingresada",
                true, "(oculta)");
        click(By.xpath("//button[@type='submit' and contains(.,'Ingresar')]"));
        pasoCaso("CPF-01", "Paso 4: botón 'Ingresar' presionado", true, "submit");

        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/login")));
        pause();
        String url = driver.getCurrentUrl();
        String pagina = textoPagina();
        boolean loginOk = url.contains("/empleado")
                && (pagina.contains("Sesión activa")
                    || pagina.contains("Ventas")
                    || pagina.contains("Panel"));
        pasoCaso("CPF-01", "Paso 5: redirección al panel del empleado", loginOk,
                "URL: " + url);

        // ================= CPF-02 + CPF-03: SELECCIÓN Y CÁLCULO =================
        driver.get(FRONT + "/empleado/ventas");
        pause();
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//h2[contains(.,'Registro de Ventas')]")));
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("input[placeholder*='Buscar por SKU o nombre']")));
        pause();
        pasoCaso("CPF-02", "Paso 1-2: módulo de ventas con catálogo cargado",
                true, "pantalla 'Registro de Ventas' visible");

        buscarProductoEnVentas("Gaseosa");
        boolean seleccionado = seleccionarDelAutocomplete("Gaseosa 3L");
        pasoCaso("CPF-02", "Pasos 3-4: P001 localizado y seleccionado",
                seleccionado, "'Gaseosa 3L' elegida del autocomplete");

        ingresarCantidad("3");
        pause();
        String preview = textoPagina();
        boolean calculoOk = preview.contains("31.50");
        pasoCaso("CPF-03", "Pasos 3-4: cálculo del total (3 x S/ 10.50)",
                calculoOk, calculoOk ? "SUBTOTAL S/ 31.50 visible"
                        : "no se muestra S/ 31.50");

        clickAgregarAlCarrito();
        pause();
        String carrito = textoPagina();
        boolean enCarrito = carrito.contains("Gaseosa 3L") && carrito.contains("31.50");
        pasoCaso("CPF-02", "Verificación: P001 x3 en el detalle (S/ 31.50)",
                enCarrito, enCarrito ? "producto e importe correctos"
                        : "detalle incompleto");

        // ================= CPF-04: COBRO Y DESCUENTO =================
        int stockAntes = Db.stock(db, p1);
        pasoCaso("CPF-04", "Precondición: stock de P001 antes de la venta",
                stockAntes == 20, "stock = " + stockAntes);

        click(By.xpath("//button[@type='submit' and contains(.,'Finalizar y Cobrar')]"));
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//*[contains(.,'Venta registrada exitosamente')]")));
        pause();
        boolean ventaOk = textoPagina().contains("Venta registrada exitosamente");
        pasoCaso("CPF-04", "Pasos 2-3: cobro completado y venta confirmada",
                ventaOk, ventaOk ? "'Venta registrada exitosamente'"
                        : "sin confirmación visible");

        int stockDespues = Db.stock(db, p1);
        long ventaId = Db.maxVentaId(db);
        boolean stockOk = stockDespues == 17;
        pasoCaso("CPF-04", "Paso 4: inventario de P001 revisado",
                stockOk, "stock " + stockAntes + " -> " + stockDespues
                        + " (esperado 17), venta #" + ventaId);

        // ================= CPF-06: VENTA REGISTRADA =================
        BigDecimal total = ventaId > ventasBaseline ? Db.ventaTotal(db, ventaId) : null;
        boolean registrada = ventaId > ventasBaseline
                && total != null && new BigDecimal("31.50").compareTo(total) == 0;
        pasoCaso("CPF-06", "Pasos 5-6: venta consultada en el registro",
                registrada, registrada
                        ? "venta #" + ventaId + " con total S/ " + total
                        : "venta no registrada o total incorrecto");

        // ================= RESULTADO DEL FLUJO =================
        boolean pass = loginOk && seleccionado && calculoOk && enCarrito
                && ventaOk && stockOk && registrada;
        System.out.println("[FLUJO] === RESULTADO OBTENIDO ===");
        System.out.println("[FLUJO] Recorrido completo: login -> selección de P001 ->"
                + " cálculo S/ 31.50 -> cobro confirmado -> venta #" + ventaId
                + " registrada por S/ " + total + ", stock P001 "
                + stockAntes + " -> " + stockDespues + ".");
        System.out.println("[FLUJO] === " + (pass ? "PASS" : "FAIL") + " ===");
        System.out.println("[FLUJO] === FIN FLUJO COMPLETO CPF-01 -> CPF-06 ===");

        assertTrue(pass,
                "FLUJO CPF-01->06 " + (pass ? "PASS" : "FAIL") + "\n"
                        + String.join("\n", reportePasos));
    }
}
