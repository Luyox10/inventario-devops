package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.*;

class Cpf08CantidadSuperiorStockTest extends UiBaseTest {

    @Test
    @DisplayName("CPF-08: Generación de comprobante y salida en Kardex (P001 x 3 = S/ 31.50)")
    void verificarComprobanteYSalidaKardex() {
        driver.findElement(By.cssSelector("[data-testid='ver-venta-confirmada']")).click();

        String comprobante = driver.findElement(By.cssSelector("[data-testid='comprobante-detalle']")).getText();
        assertTrue(comprobante.contains("P001") && comprobante.contains("31.50"),
                "Debe generarse el comprobante con P001 y total S/ 31.50");

        driver.findElement(By.cssSelector("[data-testid='ir-kardex']")).click();
        String movimientoKardex = driver.findElement(By.cssSelector("[data-testid='kardex-P001']")).getText();
        assertTrue(movimientoKardex.contains("3"),
                "Debe registrar en el Kardex la salida de 3 unidades de P001");
    }
}