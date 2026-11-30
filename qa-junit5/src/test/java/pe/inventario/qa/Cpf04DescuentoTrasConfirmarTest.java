package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-04 (RF-04): Descuento exitoso tras confirmar venta.
 * P004: stock inicial 50, cantidad a vender 5 -> stock final esperado 45.
 *
 * Pasos documentados:
 *  1. Agregar 5 unidades del producto P004 al detalle de venta.
 *  2. Proceder al cobro y completar la confirmación del pago.
 *  3. Confirmar la venta.
 *  4. Revisar el inventario del producto P004.
 *
 * El paso 4 se evidencia en pantalla: se abre el Catálogo de Productos
 * (/empleado/productos) antes y después de la venta para mostrar el
 * descuento de stock de 50 a 45 unidades, y se verifica en base de datos.
 */
class Cpf04DescuentoTrasConfirmarTest extends UiBaseTest {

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

    /** Abre el catálogo de productos, busca P004 y devuelve el texto de su fila. */
    private String filaP004EnCatalogo() {
        driver.get(FRONT + "/empleado/productos");
        pause();
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//h2[contains(.,'Catálogo de Productos')]")));
        escribir(By.cssSelector("input[placeholder*='Buscar por nombre o SKU']"), "P004");
        pause();
        WebElement fila = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//tr[.//td[contains(.,'QA P004')]]")));
        return fila.getText().replaceAll("\\s+", " ").trim();
    }

    @Test
    @DisplayName("CPF-04: descuento exitoso tras confirmar venta (P004: 50 -> 45)")
    void cpf04_descuentoStockTrasConfirmar() throws Exception {
        reportePasos.clear();
        System.out.println("[CPF-04] === INICIO CASO CPF-04 (RF-04) ===");
        System.out.println("[CPF-04] Trabajador: " + TRABAJADORA_EMAIL);

        // Precondición: P004 con stock actual de 50 unidades
        int stockInicial = Db.stock(db, p4);
        pasoCaso("CPF-04", "Precondición: P004 con stock actual",
                stockInicial == 50, "stock = " + stockInicial + " unidades");

        // Sesión del trabajador en el módulo de ventas
        asegurarVentasTrabajadora();

        // Evidencia ANTES: catálogo de productos muestra P004 con 50 uds
        String filaAntes = filaP004EnCatalogo();
        boolean antesOk = filaAntes.contains("50 und");
        pasoCaso("CPF-04", "Evidencia ANTES: catálogo muestra P004",
                antesOk, filaAntes.isEmpty() ? "(sin fila)" : filaAntes);

        // Paso 1: agregar 5 unidades de P004 al detalle de venta
        irAVentasEmpleado();
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("input[placeholder*='Buscar por SKU o nombre']")));
        buscarProductoEnVentas("QA P004");
        boolean seleccionado = seleccionarDelAutocomplete("QA P004");
        ingresarCantidad("5");
        clickAgregarAlCarrito();
        pause();
        String detalle = textoPagina();
        boolean detalleOk = detalle.contains("QA P004")
                && detalle.contains("TOTAL A COBRAR")
                && detalle.contains("50.00");
        pasoCaso("CPF-04", "Paso 1: 5 unidades de P004 en el detalle de venta",
                seleccionado && detalleOk,
                detalleOk ? "P004 x5, TOTAL A COBRAR S/ 50.00"
                        : "detalle incompleto (producto o total no visibles)");

        // Pasos 2-3: proceder al cobro y confirmar la venta
        // (en la app el cobro y el registro son un solo paso: 'Finalizar y Cobrar')
        click(By.xpath("//button[@type='submit' and contains(.,'Finalizar y Cobrar')]"));
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//*[contains(.,'Venta registrada exitosamente')]")));
        pause();
        boolean ventaOk = textoPagina().contains("Venta registrada exitosamente");
        pasoCaso("CPF-04", "Pasos 2-3: cobro completado y venta confirmada",
                ventaOk, ventaOk ? "'Venta registrada exitosamente'"
                        : "sin confirmación visible");

        // Paso 4: revisar el inventario del producto P004
        int stockFinal = Db.stock(db, p4);
        long ventaId = Db.maxVentaId(db);
        boolean stockOk = stockFinal == 45;
        boolean ventaRegistrada = ventaId > ventasBaseline;
        pasoCaso("CPF-04", "Paso 4a: inventario de P004 en base de datos",
                stockOk, "stock final = " + stockFinal
                        + " (esperado 45), venta #" + ventaId
                        + (ventaRegistrada ? " registrada" : " NO registrada"));

        // Evidencia DESPUÉS: el catálogo muestra el stock ya descontado
        String filaDespues = filaP004EnCatalogo();
        boolean despuesOk = filaDespues.contains("45 und");
        pasoCaso("CPF-04", "Paso 4b: catálogo muestra el stock descontado",
                despuesOk, filaDespues.isEmpty() ? "(sin fila)" : filaDespues);

        finCaso("CPF-04",
                "El sistema procesa la venta exitosamente y descuenta exactamente"
                        + " 5 unidades de P004: el catálogo pasó de '50 uds' a"
                        + " '45 uds' (venta #" + ventaId + " por S/ 50.00).",
                stockInicial == 50 && antesOk && seleccionado && detalleOk
                        && ventaOk && stockOk && ventaRegistrada && despuesOk);
    }
}
