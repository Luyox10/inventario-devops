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
 * DEFECTO CONOCIDO (FAIL documentado): el producto desaparece del carrito al
 * cambiar de módulo. El estado del carrito vive en memoria de la SPA
 * (useState en VentasPage); al navegar a otro módulo el componente se
 * desmonta y la operación pendiente se pierde.
 *
 * Este test ejercita el cambio de MÓDULO (Ventas -> Dashboard -> Ventas) y
 * verifica la persistencia esperada. FALLA mientras el defecto exista.
 */
class Cpf05PersistenciaCarritoTest extends UiBaseTest {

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
        reportePasos.clear();
        System.out.println("[CPF-05] === INICIO CASO CPF-05 (RF-05) ===");
        System.out.println("[CPF-05] Trabajador: " + TRABAJADORA_EMAIL);

        // Pasos 1-4: módulo de ventas, P002 x4 en el carrito
        asegurarVentasTrabajadora();
        buscarProductoEnVentas("QA P002");
        boolean seleccionado = seleccionarDelAutocomplete("QA P002");
        ingresarCantidad("4");
        clickAgregarAlCarrito();
        pause();
        String antes = textoPagina();
        boolean enCarrito = antes.contains("QA P002") && antes.contains("TOTAL A COBRAR");
        pasoCaso("CPF-05", "Pasos 1-4: P002 x4 en el carrito",
                seleccionado && enCarrito, enCarrito ? "producto y total visibles"
                        : "carrito sin P002");

        // Pasos 5-6: cambiar a otro módulo y regresar a Ventas.
        // Se espera a que el Dashboard se renderice y se mantiene visible
        // un momento para que el cambio de página se aprecie en el recorrido.
        driver.get(FRONT + "/empleado/dashboard");
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("h2")));
        pause();
        try {
            Thread.sleep(2500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        irAVentasEmpleado();
        pause();
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        pasoCaso("CPF-05", "Pasos 5-6: cambio a Dashboard y regreso a Ventas",
                textoPagina().contains("Registro de Ventas"),
                "módulo de ventas recargado");

        // Paso 7: verificar si el producto continúa en el carrito
        String despues = textoPagina();
        boolean conserva = despues.contains("QA P002") && despues.contains("TOTAL A COBRAR");
        pasoCaso("CPF-05", "Paso 7: producto continúa en el carrito",
                conserva, conserva ? "P002 y total conservados"
                        : "P002 desapareció del carrito");

        finCaso("CPF-05",
                conserva
                        ? "El sistema conserva el producto P002 y la cantidad de 4"
                                + " unidades en el carrito."
                        : "FAIL documentado: el producto P002 desaparece del carrito"
                                + " al cambiar de módulo; el sistema no conserva la"
                                + " operación pendiente.",
                seleccionado && enCarrito && conserva);
    }
}
