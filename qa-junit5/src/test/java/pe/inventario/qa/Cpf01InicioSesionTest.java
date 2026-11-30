package pe.inventario.qa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CPF-01 (RF-01): Inicio de sesión con credenciales válidas (Empleado).
 * Pasos: ingresar a /login, escribir credenciales del trabajador y enviar.
 * Esperado: el sistema autentica y redirige al panel del empleado.
 */
class Cpf01InicioSesionTest extends UiBaseTest {

    private static final String EMPLEADO_EMAIL = "empleado@inventario.com";
    private static final String EMPLEADO_PASSWORD = "123456";

    @Test
    @DisplayName("CPF-01: inicio de sesión con credenciales válidas redirige al panel del empleado")
    void cpf01_inicioSesionCredencialesValidas() {
        driver.get(FRONT + "/login");
        pause();

        loginUi(EMPLEADO_EMAIL, EMPLEADO_PASSWORD);

        wait.until(ExpectedConditions.urlContains("/empleado"));
        pause();
        assertTrue(driver.getCurrentUrl().contains("/empleado"),
                "Debe redirigir al módulo del empleado, URL actual: "
                        + driver.getCurrentUrl());
        assertTrue(textoPagina().contains("Sesión activa")
                        || textoPagina().contains("Ventas")
                        || textoPagina().contains("Panel"),
                "Debe mostrarse el panel principal del empleado");
        System.out.println("[CPF-01] === PASS === login " + EMPLEADO_EMAIL
                + " -> " + driver.getCurrentUrl());
    }
}
