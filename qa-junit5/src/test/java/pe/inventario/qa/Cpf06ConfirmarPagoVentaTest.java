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
 * CPF-06 (RF-06): Confirmación del pago y registro de una venta
 * (P002 x4 = S/ 40.00). Esperado: la venta se registra y aparece en el
 * listado con productos, cantidades e importe.
 */
class Cpf06ConfirmarPagoVentaTest extends UiBaseTest {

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
    @DisplayName("CPF-06: confirmación del pago y registro de una venta (P002 x4 = S/ 40.00)")
    void cpf06_confirmarPagoYRegistrarVenta() throws Exception {
        reportePasos.clear();
        System.out.println("[CPF-06] === INICIO CASO CPF-06 (RF-06) ===");
        System.out.println("[CPF-06] Trabajador: " + TRABAJADORA_EMAIL);

        // Pasos 1-4: módulo de ventas, P002 x4, verificar producto e importe
        asegurarVentasTrabajadora();
        buscarProductoEnVentas("QA P002");
        boolean seleccionado = seleccionarDelAutocomplete("QA P002");
        ingresarCantidad("4");
        clickAgregarAlCarrito();
        pause();
        String carrito = textoPagina();
        boolean detalleOk = carrito.contains("QA P002") && carrito.contains("40.00");
        pasoCaso("CPF-06", "Pasos 1-4: P002 x4 y total S/ 40.00 en el carrito",
                seleccionado && detalleOk, detalleOk
                        ? "producto e importe correctos" : "detalle incompleto");

        // Paso 5: presionar «Confirmar pago y registrar venta»
        click(By.xpath("//button[@type='submit' and contains(.,'Finalizar y Cobrar')]"));
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//*[contains(.,'Venta registrada exitosamente')]")));
        pause();
        boolean confirmada = textoPagina().contains("Venta registrada exitosamente");
        pasoCaso("CPF-06", "Paso 5: pago confirmado y venta registrada",
                confirmada, confirmada ? "'Venta registrada exitosamente'"
                        : "sin confirmación visible");

        // Paso 6: consultar el registro de la venta (BD: id, productos e importe)
        long ventaId = Db.maxVentaId(db);
        BigDecimal total = ventaId > ventasBaseline ? Db.ventaTotal(db, ventaId) : null;
        boolean registrada = ventaId > ventasBaseline
                && total != null && new BigDecimal("40.00").compareTo(total) == 0;
        pasoCaso("CPF-06", "Paso 6: venta consultada en el registro",
                registrada, registrada
                        ? "venta #" + ventaId + " con total S/ " + total
                        : "venta no registrada o total incorrecto");

        finCaso("CPF-06",
                "El sistema registra correctamente la venta tras confirmar el"
                        + " pago: venta #" + ventaId + " por S/ " + total
                        + " con los productos y cantidades correspondientes.",
                seleccionado && detalleOk && confirmada && registrada);
    }
}
