package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-03 (RF-03): Cálculo correcto del total para un solo producto
 * (P001 x 3 = S/ 31.50). Esperado: subtotal y total de S/ 31.50.
 */
class Cpf03CalculoTotalUnProductoTest extends UiBaseTest {

    private long ventasBaseline;

    @BeforeEach
    void fixtures() throws Exception {
        Db.upsertProducto(db, "QA-P001", "Gaseosa 3L", "10.50", 20, 1);
        ventasBaseline = Db.maxVentaId(db);
    }

    @AfterEach
    void limpiar() throws Exception {
        Db.deleteVentasDesde(db, ventasBaseline);
    }

    @Test
    @DisplayName("CPF-03: cálculo correcto del total para un solo producto (S/ 10.50 x 3 = S/ 31.50)")
    void cpf03_calculoTotalUnProducto() {
        reportePasos.clear();
        System.out.println("[CPF-03] === INICIO CASO CPF-03 (RF-03) ===");
        System.out.println("[CPF-03] Trabajador: " + TRABAJADORA_EMAIL);

        // Pasos 1-2: registro de venta y selección de P001
        asegurarVentasTrabajadora();
        buscarProductoEnVentas("Gaseosa");
        boolean seleccionado = seleccionarDelAutocomplete("Gaseosa 3L");
        pasoCaso("CPF-03", "Pasos 1-2: P001 seleccionado en el registro de venta",
                seleccionado, "'Gaseosa 3L' (S/ 10.50 c/u)");

        // Pasos 3-4: cantidad 3 y verificación del cálculo
        ingresarCantidad("3");
        pause();
        String preview = textoPagina();
        boolean subtotalOk = preview.contains("31.50");
        pasoCaso("CPF-03", "Pasos 3-4: subtotal calculado con cantidad 3",
                subtotalOk, subtotalOk ? "SUBTOTAL S/ 31.50 visible"
                        : "no se muestra S/ 31.50");

        clickAgregarAlCarrito();
        pause();
        String pagina = textoPagina();
        boolean totalOk = pagina.contains("TOTAL A COBRAR") && pagina.contains("31.50");
        pasoCaso("CPF-03", "Verificación: TOTAL A COBRAR = S/ 31.50",
                totalOk, totalOk ? "total del carrito S/ 31.50"
                        : "total incorrecto o ausente");

        finCaso("CPF-03",
                "El sistema calcula correctamente el subtotal y el total de la"
                        + " venta por S/ 31.50 (3 x S/ 10.50).",
                seleccionado && subtotalOk && totalOk);
    }
}
