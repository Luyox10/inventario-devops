package pe.inventario.qa;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-08 (RF-08): Rechazo de productos con cantidad superior al stock
 * disponible (P002: stock 30, intento 31). Esperado: el sistema rechaza la
 * cantidad, muestra mensaje y no agrega el producto al carrito.
 */
class Cpf08CantidadSuperiorStockTest extends UiBaseTest {

    private int p2;
    private long ventasBaseline;

    @BeforeEach
    void fixtures() throws Exception {
        p2 = Db.upsertProducto(db, "QA-P002", "QA P002", "10.00", 30, 1);
        ventasBaseline = Db.maxVentaId(db);
    }

    @AfterEach
    void limpiar() throws Exception {
        Db.deleteVentasDesde(db, ventasBaseline);
    }

    @Test
    @DisplayName("CPF-08: rechazo de cantidad superior al stock disponible (P002: 31 > 30)")
    void cpf08_cantidadSuperiorStockRechazada() throws Exception {
        reportePasos.clear();
        System.out.println("[CPF-08] === INICIO CASO CPF-08 (RF-08) ===");
        System.out.println("[CPF-08] Trabajador: " + TRABAJADORA_EMAIL);

        // Precondición: P002 con stock 30
        int stockInicial = Db.stock(db, p2);
        pasoCaso("CPF-08", "Precondición: stock de P002",
                stockInicial == 30, "stock = " + stockInicial);

        // Pasos 1-3: módulo de ventas, buscar P002 e ingresar 31 unidades
        asegurarVentasTrabajadora();
        buscarProductoEnVentas("QA P002");
        boolean seleccionado = seleccionarDelAutocomplete("QA P002");
        ingresarCantidad("31");
        pasoCaso("CPF-08", "Pasos 1-3: P002 seleccionado, cantidad 31 ingresada",
                seleccionado, "cantidad solicitada: 31 (stock: 30)");

        // Pasos 4-5: intentar agregar al carrito y verificar la respuesta
        clickAgregarAlCarrito();
        pause();
        String pagina = textoPagina();
        boolean alerta = pagina.contains("Stock insuficiente");
        pasoCaso("CPF-08", "Pasos 4-5: respuesta del sistema al exceder stock",
                alerta, alerta ? "'Stock insuficiente' visible"
                        : "sin mensaje de stock insuficiente");

        // Paso 6: el producto no se agregó y no hay venta con esa cantidad
        boolean noAgregado = !pagina.contains("TOTAL A COBRAR");
        int stockFinal = Db.stock(db, p2);
        boolean stockIntacto = stockFinal == 30;
        pasoCaso("CPF-08", "Paso 6: producto no agregado y stock sin cambios",
                noAgregado && stockIntacto,
                "sin 'TOTAL A COBRAR', stock = " + stockFinal);

        finCaso("CPF-08",
                "El sistema rechaza la cantidad de 31 unidades porque el stock"
                        + " disponible es 30, muestra el mensaje de stock"
                        + " insuficiente y no registra la venta.",
                stockInicial == 30 && seleccionado && alerta
                        && noAgregado && stockIntacto);
    }
}
