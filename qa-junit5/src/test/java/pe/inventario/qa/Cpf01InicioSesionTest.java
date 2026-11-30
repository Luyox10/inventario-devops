package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-01 (RF-01): Inicio de sesión con credenciales válidas.
 * Trabajador: luciana.emp@inventario.com / luciana123.
 * Esperado: el sistema valida las credenciales y redirige al panel principal.
 */
class Cpf01InicioSesionTest extends UiBaseTest {

    @Test
    @DisplayName("CPF-01: inicio de sesión con credenciales válidas redirige al panel del empleado")
    void cpf01_inicioSesionCredencialesValidas() {
        reportePasos.clear();
        System.out.println("[CPF-01] === INICIO CASO CPF-01 (RF-01) ===");
        System.out.println("[CPF-01] Trabajador: " + TRABAJADORA_EMAIL);

        // Paso 1: ingresar a la página de inicio de sesión
        driver.get(FRONT + "/login");
        pause();
        boolean enLogin = driver.getCurrentUrl().contains("/login");
        pasoCaso("CPF-01", "Paso 1: ingreso a la página de login", enLogin,
                "URL: " + driver.getCurrentUrl());

        // Pasos 2-4: introducir credenciales y presionar Iniciar sesión
        escribir(By.cssSelector("input[type='email']"), TRABAJADORA_EMAIL);
        pasoCaso("CPF-01", "Paso 2: correo del trabajador ingresado",
                true, TRABAJADORA_EMAIL);
        escribir(By.cssSelector("input[type='password']"), TRABAJADORA_PASSWORD);
        pasoCaso("CPF-01", "Paso 3: contraseña correcta ingresada",
                true, "(oculta)");
        click(By.xpath("//button[@type='submit' and contains(.,'Ingresar')]"));
        pasoCaso("CPF-01", "Paso 4: botón 'Ingresar' presionado", true, "submit");

        // Paso 5: verificar la pantalla resultante
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/login")));
        pause();
        String url = driver.getCurrentUrl();
        String pagina = textoPagina();
        boolean enPanel = url.contains("/empleado")
                && (pagina.contains("Sesión activa")
                    || pagina.contains("Ventas")
                    || pagina.contains("Panel"));
        pasoCaso("CPF-01", "Paso 5: redirección al panel del empleado", enPanel,
                "URL: " + url);

        finCaso("CPF-01",
                "El sistema valida las credenciales de " + TRABAJADORA_EMAIL
                        + " y permite el acceso al panel principal del empleado.",
                enLogin && enPanel);
    }
}
