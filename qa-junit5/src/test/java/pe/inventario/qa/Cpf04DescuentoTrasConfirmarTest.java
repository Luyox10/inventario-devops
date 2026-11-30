package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-04 (RF-04): Descuento exitoso tras confirmar venta (P004: 50 -> 45).
 * Esperado: la venta se procesa y el stock queda en 45 unidades.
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

    @Test
    @DisplayName("CPF-04: descuento exitoso tras confirmar venta (P004: 50 -> 45)")
    void cpf04_descuentoStockTrasConfirmar() throws Exception {
        reportePasos.clear();
        System.out.println("[CPF-04] === INICIO CASO CPF-04 (RF-04) ===");
        System.out.println("[CPF-04] Trabajador: " + TRABAJADORA_EMAIL);

        // Precondición: P004 con stock 50
        int stockInicial = Db.stock(db, p4);
        pasoCaso("CPF-04", "Precondición: stock inicial de P004",
                stockInicial == 50, "stock = " + stockInicial);

        // Paso 1: agregar 5 unidades de P004 al detalle
        asegurarVentasTrabajadora();
        buscarProductoEnVentas("QA P004");
        boolean seleccionado = seleccionarDelAutocomplete("QA P004");
        ingresarCantidad("5");
        clickAgregarAlCarrito();
        pasoCaso("CPF-04", "Paso 1: 5 unidades de P004 en el carrito",
                seleccionado && textoPagina().contains("QA P004"),
                "producto agregado al detalle");

        // Pasos 2-3: proceder al cobro y confirmar la venta
        click(By.xpath("//button[@type='submit' and contains(.,'Finalizar y Cobrar')]"));
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//*[contains(.,'Venta registrada exitosamente')]")));
        pause();
        boolean ventaOk = textoPagina().contains("Venta registrada exitosamente");
        pasoCaso("CPF-04", "Pasos 2-3: cobro confirmado y venta registrada",
                ventaOk, ventaOk ? "'Venta registrada exitosamente'"
                        : "sin confirmación visible");

        // Paso 4: revisar el inventario de P004
        int stockFinal = Db.stock(db, p4);
        boolean stockOk = stockFinal == 45;
        pasoCaso("CPF-04", "Paso 4: inventario de P004 revisado",
                stockOk, "stock final = " + stockFinal + " (esperado 45)");

        finCaso("CPF-04",
                "El sistema procesa la venta exitosamente y descuenta exactamente"
                        + " 5 unidades, dejando un stock final de 45 unidades.",
                stockInicial == 50 && seleccionado && ventaOk && stockOk);
    }
}
