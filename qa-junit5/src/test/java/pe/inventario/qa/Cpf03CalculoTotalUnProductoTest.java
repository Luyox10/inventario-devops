package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.*;

class Cpf03CalculoTotalUnProductoTest extends UiBaseTest {

    @Test
    @DisplayName("CPF-03: Cálculo correcto del total para un solo producto (P001 x 3 = S/ 31.50)")
    void calcularTotalUnProducto() {
        driver.findElement(By.cssSelector("[data-testid='seleccionar-producto-P001']")).click();

        driver.findElement(By.cssSelector("[data-testid='cantidad-producto']")).clear();
        driver.findElement(By.cssSelector("[data-testid='cantidad-producto']")).sendKeys("3");

        String subtotal = driver.findElement(By.cssSelector("[data-testid='subtotal-venta']")).getText().trim();
        String total = driver.findElement(By.cssSelector("[data-testid='total-venta']")).getText().trim();

        assertTrue(subtotal.contains("31.50"), "El subtotal debe ser S/ 31.50");
        assertTrue(total.contains("31.50"), "El total debe ser S/ 31.50");
    }
}