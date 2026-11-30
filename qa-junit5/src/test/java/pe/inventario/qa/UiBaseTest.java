package pe.inventario.qa;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Base para pruebas E2E visuales con Selenium WebDriver.
 * Navegador REAL (NO headless): intenta Chrome y cae a Edge (Selenium Manager
 * resuelve el driver automaticamente). La pausa SLOW_MS hace visible cada
 * accion para la demostracion en pantalla.
 *
 * Configurable:
 *   -Dqa.ui.url=http://localhost:5173   (URL del frontend)
 *   -Dui.slow.ms=600  o  env UI_SLOW_MS (pausa entre acciones, ms)
 */
public abstract class UiBaseTest extends QaBase {

    protected static final String FRONT =
            System.getProperty("qa.ui.url", "http://localhost:5173");

    protected static final long SLOW_MS = Long.parseLong(
            System.getProperty("ui.slow.ms",
                    System.getenv().getOrDefault("UI_SLOW_MS", "600")));

    /** Credenciales estandar del trabajador para todos los casos CPF. */
    protected static final String TRABAJADORA_EMAIL = "luciana.emp@inventario.com";
    protected static final String TRABAJADORA_PASSWORD = "luciana123";

    protected static WebDriver driver;
    protected static WebDriverWait wait;

    @BeforeAll
    static void initBrowser() {
        driver = createDriver();
        driver.manage().window().maximize();
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    @AfterAll
    static void closeBrowser() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    private static WebDriver createDriver() {
        try {
            return new ChromeDriver();
        } catch (Throwable chromeFail) {
            System.out.println("[UiBaseTest] Chrome no disponible (" + chromeFail.getMessage()
                    + "). Usando Microsoft Edge.");
            return new EdgeDriver();
        }
    }

    /** Pausa visible para la demo. */
    protected static void pause() {
        try {
            Thread.sleep(SLOW_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Escribe texto tecla a tecla (visible) en un input localizado por By.
     *  Reintenta si el valor final no coincide (React puede re-renderizar). */
    protected void escribir(By by, String texto) {
        for (int intento = 0; intento < 4; intento++) {
            WebElement el = wait.until(ExpectedConditions.elementToBeClickable(by));
            el.click();
            el.clear();
            for (char ch : texto.toCharArray()) {
                el.sendKeys(String.valueOf(ch));
                try {
                    Thread.sleep(Math.min(90, SLOW_MS / 8));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            pause();
            String valor = el.getDomProperty("value");
            if (texto.equals(valor)) return;
            System.out.println("[escribir] intento " + (intento + 1)
                    + " no registro '" + texto + "' (valor='" + valor + "'), reintentando");
        }
    }

    protected void click(By by) {
        wait.until(ExpectedConditions.elementToBeClickable(by)).click();
        pause();
    }

    /** Login visual: completa el formulario y espera salir de /login. */
    protected void loginUi(String email, String password) {
        driver.get(FRONT + "/login");
        pause();
        escribir(By.cssSelector("input[type='email']"), email);
        escribir(By.cssSelector("input[type='password']"), password);
        click(By.xpath("//button[@type='submit' and contains(.,'Ingresar')]"));
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/login")));
        pause();
    }

    protected void irAVentasEmpleado() {
        driver.get(FRONT + "/empleado/ventas");
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//h2[contains(.,'Registro de Ventas')]")));
        pause();
    }

    /**
     * Garantiza sesión del trabajador (luciana.emp@inventario.com) y deja el
     * navegador en el módulo de Registro de Ventas con el catálogo cargado.
     */
    protected void asegurarVentasTrabajadora() {
        driver.get(FRONT + "/empleado/ventas");
        pause();
        if (driver.getCurrentUrl().contains("/login")) {
            loginUi(TRABAJADORA_EMAIL, TRABAJADORA_PASSWORD);
            irAVentasEmpleado();
        } else {
            wait.until(ExpectedConditions.presenceOfElementLocated(
                    By.xpath("//h2[contains(.,'Registro de Ventas')]")));
        }
        wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("input[placeholder*='Buscar por SKU o nombre']")));
        pause();
    }

    /** Busca un producto en el autocomplete de la pantalla de ventas. */
    protected void buscarProductoEnVentas(String texto) {
        escribir(By.cssSelector("input[placeholder*='Buscar por SKU o nombre']"), texto);
    }

    /** Devuelve los items visibles del dropdown del autocomplete. */
    protected List<WebElement> itemsAutocomplete() {
        return driver.findElements(By.xpath(
                "//input[contains(@placeholder,'Buscar por SKU o nombre')]"
                        + "/following::button[.//div or contains(.,'SKU')]"));
    }

    /**
     * Selecciona el item del autocomplete que contiene el texto dado.
     * El dropdown se re-renderiza con cada tecla (React), asi que el elemento
     * puede quedar stale entre localizarlo y clicarlo: se reintenta con
     * Actions (dispara mousedown+click reales, necesarios porque el item
     * usa onMouseDown+preventDefault) durante ~15s, con esperas cortas de 2s.
     * Si el item no aparece, se re-dispara la busqueda (espacio+backspace
     * regenera el onChange del input sin cambiar el texto buscado).
     */
    protected boolean seleccionarDelAutocomplete(String texto) {
        By item = By.xpath("//button[.//div[contains(.,'" + texto + "')]]");
        By buscador = By.cssSelector("input[placeholder*='Buscar por SKU o nombre']");
        WebDriverWait waitCorto = new WebDriverWait(driver, Duration.ofSeconds(2));
        long deadline = System.currentTimeMillis() + 30000;
        while (System.currentTimeMillis() < deadline) {
            try {
                WebElement el = waitCorto.until(ExpectedConditions.elementToBeClickable(item));
                new Actions(driver).moveToElement(el).pause(Duration.ofMillis(150)).click().perform();
                pause();
                return true;
            } catch (StaleElementReferenceException | ElementClickInterceptedException e) {
                // React re-renderizo o algo tapo el item; reintentar con el elemento fresco
            } catch (TimeoutException e) {
                // El item aun no aparece: re-enfocar y re-disparar el onChange
                try {
                    WebElement input = driver.findElement(buscador);
                    input.click();
                    input.sendKeys(" ");
                    input.sendKeys(org.openqa.selenium.Keys.BACK_SPACE);
                    System.out.println("[seleccionarDelAutocomplete] retry '" + texto
                            + "' | input='" + input.getDomProperty("value")
                            + "' | matches=" + driver.findElements(item).size());
                } catch (Exception diag) {
                    System.out.println("[seleccionarDelAutocomplete] retry '" + texto
                            + "' | buscador no disponible: " + diag.getMessage());
                }
            } catch (Exception e) {
                // cualquier otro error transitorio: seguir reintentando hasta el deadline
            }
            try {
                Thread.sleep(250);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        System.out.println("[seleccionarDelAutocomplete] FALLO '" + texto
                + "' tras 30s | matches finales=" + driver.findElements(item).size());
        return false;
    }

    protected void ingresarCantidad(String qty) {
        escribir(By.cssSelector("input[type='number']"), qty);
    }

    protected void clickAgregarAlCarrito() {
        click(By.xpath("//button[contains(.,'Agregar al carrito')]"));
    }

    protected WebElement botonAgregarAlCarrito() {
        return driver.findElement(By.xpath("//button[contains(.,'Agregar al carrito')]"));
    }

    /** Texto completo visible de la pagina (para aserciones de mensajes). */
    protected String textoPagina() {
        return driver.findElement(By.tagName("body")).getText();
    }

    // ---------- Reporte por pasos estilo caso de prueba ----------

    protected final List<String> reportePasos = new ArrayList<>();

    /** Imprime un paso del caso: [TAG]  [OK|FALLA] descripcion -> obtenido. */
    protected void pasoCaso(String tag, String descripcion, boolean ok, String obtenido) {
        String linea = String.format("  [%s] %s -> obtenido: %s",
                ok ? "OK" : "FALLA", descripcion, obtenido);
        reportePasos.add(linea);
        System.out.println("[" + tag + "]" + linea);
    }

    /** Imprime resultado obtenido + PASS/FAIL y falla el test si pass=false. */
    protected void finCaso(String tag, String resultadoObtenido, boolean pass) {
        System.out.println("[" + tag + "] === RESULTADO OBTENIDO ===");
        System.out.println("[" + tag + "] " + resultadoObtenido);
        System.out.println("[" + tag + "] === " + (pass ? "PASS" : "FAIL") + " ===");
        assertTrue(pass,
                tag + " " + (pass ? "PASS" : "FAIL") + "\n" + String.join("\n", reportePasos));
    }
}
