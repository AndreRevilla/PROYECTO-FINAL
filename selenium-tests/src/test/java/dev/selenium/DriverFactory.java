package dev.selenium;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

import java.net.MalformedURLException;
import java.net.URI;

public final class DriverFactory {

	private DriverFactory() {}

	// La URL de la app viene de fuera: así sirve en tu Mac y dentro de Jenkins
	public static String baseUrl() {
		return System.getenv().getOrDefault("APP_URL", "http://localhost:8080");
	}

	public static WebDriver create() {
		ChromeOptions options = new ChromeOptions();
		options.addArguments("--headless=new", "--no-sandbox",
			"--disable-dev-shm-usage", "--window-size=1280,800");

		// Si existe SELENIUM_REMOTE_URL se usa un navegador en otro contenedor (Jenkins);
		// si no, Chrome local, cuyo driver descarga Selenium Manager solo.
		String remote = System.getenv("SELENIUM_REMOTE_URL");
		if (remote != null && !remote.isBlank()) {
			try {
				return new RemoteWebDriver(URI.create(remote).toURL(), options);
			} catch (MalformedURLException e) {
				throw new IllegalStateException("SELENIUM_REMOTE_URL inválida: " + remote, e);
			}
		}
		return new ChromeDriver(options);
	}
}
