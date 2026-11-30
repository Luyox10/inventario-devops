package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.*;

class Cpf01InicioSesionTest extends UiBaseTest {

    @Test
    @DisplayName("CPF-01: Inicio de sesión con credenciales válidas")
    void iniciarSesionConCredencialesValidas() {
        driver.findElement(By.cssSelector("[data-testid='login-usuario']")).clear();
        driver.findElement(By.cssSelector("[data-testid='login-usuario']")).sendKeys("trabajador");

        driver.findElement(By.cssSelector("[data-testid='login-password']")).clear();
        driver.findElement(By.cssSelector("[data-testid='login-password']")).sendKeys("password123");

        driver.findElement(By.cssSelector("[data-testid='btn-login']")).click();

        String panelTitulo = driver.findElement(By.cssSelector("[data-testid='panel-principal']")).getText().trim();
        assertFalse(panelTitulo.isBlank(), "Debe redirigir al panel principal tras iniciar sesión");
    }

}