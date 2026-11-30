package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.*;

class Cpf04DescuentoTrasConfirmarTest extends UiBaseTest {

    @Test
    @DisplayName("CPF-04: Descuento exitoso tras confirmar venta (P004: 50 -> -5 = 45)")
    void descontarStockTrasConfirmarVenta() {
        driver.findElement(By.cssSelector("[data-testid='seleccionar-producto-P004']")).click();
        driver.findElement(By.cssSelector("[data-testid='cantidad-producto']")).clear();
        driver.findElement(By.cssSelector("[data-testid='cantidad-producto']")).sendKeys("5");

        driver.findElement(By.cssSelector("[data-testid='btn-confirmar-venta']")).click();
        driver.findElement(By.cssSelector("[data-testid='btn-confirmar-pago']")).click();

        String stockFinal = driver.findElement(By.cssSelector("[data-testid='stock-P004']")).getText().trim();
        assertTrue(stockFinal.contains("45"), "El stock final de P004 debe quedar en 45 unidades");
    }
}