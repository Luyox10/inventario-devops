package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.*;

class Cpf02SeleccionProductoActivoTest extends UiBaseTest {

    @Test
    @DisplayName("CPF-02: Selección exitosa de producto activo (P001)")
    void seleccionarProductoActivo() {
        driver.findElement(By.cssSelector("[data-testid='buscar-producto']")).clear();
        driver.findElement(By.cssSelector("[data-testid='buscar-producto']")).sendKeys("P001");

        driver.findElement(By.cssSelector("[data-testid='seleccionar-producto-P001']")).click();

        String detalleVenta = driver.findElement(By.cssSelector("[data-testid='detalle-venta']")).getText();
        assertTrue(detalleVenta.contains("P001"), "El producto activo P001 debe incorporarse al detalle de venta");
    }
}