package dev.selenium;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class StudentsRegistrationSeleniumTest {

	private WebDriver driver;
	private WebDriverWait wait;

	@BeforeEach
	void abrirFormulario() {
		driver = DriverFactory.create();
		wait = new WebDriverWait(driver, Duration.ofSeconds(15));
		driver.get(DriverFactory.baseUrl() + "/students.html");
	}

	@AfterEach
	void cerrarNavegador() {
		if (driver != null) driver.quit();
	}

	// Email distinto en cada corrida: la prueba no depende de datos previos
	private String emailUnico() {
		return "test." + UUID.randomUUID() + "@ucsp.edu.pe";
	}

	private void registrar(String nombre, String apellido, String email) {
		if (!nombre.isEmpty()) driver.findElement(By.id("name")).sendKeys(nombre);
		if (!apellido.isEmpty()) driver.findElement(By.id("surname")).sendKeys(apellido);
		if (!email.isEmpty()) driver.findElement(By.id("email")).sendKeys(email);
		driver.findElement(By.id("register-button")).click();
	}

	// Espera a que el script de la página escriba el código HTTP en #message
	private String esperarCodigoHttp() {
		return wait.until(d -> {
			String status = d.findElement(By.id("message")).getDomAttribute("data-status");
			return (status == null || status.isEmpty()) ? null : status;
		});
	}

	@Test
	void ST01_registraEstudianteValido() {
		registrar("Ana", "Quispe", emailUnico());

		assertEquals("201", esperarCodigoHttp());
		assertEquals("Student registered successfully",
			driver.findElement(By.id("message")).getText());
	}

	@Test
	void ST02_rechazaEstudianteDuplicado() {
		String email = emailUnico();
		registrar("Luis", "Mamani", email);
		assertEquals("201", esperarCodigoHttp());

		driver.get(DriverFactory.baseUrl() + "/students.html");
		registrar("Luis", "Mamani", email);

		assertEquals("409", esperarCodigoHttp());
	}

	@Test
	void ST03_rechazaNombreVacio() {
		registrar("", "Quispe", emailUnico());

		assertEquals("400", esperarCodigoHttp());
	}
}
