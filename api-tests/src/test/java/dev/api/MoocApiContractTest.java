package dev.api;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.notNullValue;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MoocApiContractTest {

    private static final long MAX_RESPONSE_TIME_MS = 2000L;
    private static String sharedStudentEmail;
    private static String createdCourseId;

    @BeforeAll
    static void setup() {
        RestAssured.baseURI = System.getenv().getOrDefault("APP_URL", "http://localhost:8030");
        sharedStudentEmail = "api." + UUID.randomUUID().toString().substring(0, 8) + "@ucsp.edu.pe";
        createdCourseId = UUID.randomUUID().toString();
    }

    @Test
    @Order(1)
    void api01_healthCheckShouldReturnOkWithinSla() {
        given()
            .accept(ContentType.JSON)
        .when()
            .get("/health-check")
        .then()
            .statusCode(200)
            .time(lessThan(MAX_RESPONSE_TIME_MS))
            .body("application", equalTo("mooc_backend"))
            .body("status", equalTo("ok"));
    }

    @Test
    @Order(2)
    void api02_postStudentShouldCreateStudentAndReturn201() {
        String payload = String.format(
            "{\"name\":\"Lucia\",\"surname\":\"Mendoza\",\"email\":\"%s\"}",
            sharedStudentEmail
        );

        given()
            .contentType(ContentType.JSON)
            .body(payload)
        .when()
            .post("/students")
        .then()
            .statusCode(201)
            .time(lessThan(MAX_RESPONSE_TIME_MS))
            .body(equalTo("Student registered successfully"));
    }

    @Test
    @Order(3)
    void api03_postDuplicateStudentShouldReturn409Conflict() {
        String payload = String.format(
            "{\"name\":\"Lucia\",\"surname\":\"Mendoza\",\"email\":\"%s\"}",
            sharedStudentEmail
        );

        given()
            .contentType(ContentType.JSON)
            .body(payload)
        .when()
            .post("/students")
        .then()
            .statusCode(409)
            .time(lessThan(MAX_RESPONSE_TIME_MS))
            .body(containsString(sharedStudentEmail));
    }

    @Test
    @Order(4)
    void api04_postInvalidStudentEmailShouldReturn400BadRequest() {
        String payload = "{\"name\":\"Carlos\",\"surname\":\"Ruiz\",\"email\":\"correo-invalido\"}";

        given()
            .contentType(ContentType.JSON)
            .body(payload)
        .when()
            .post("/students")
        .then()
            .statusCode(400)
            .time(lessThan(MAX_RESPONSE_TIME_MS));
    }

    @Test
    @Order(5)
    void api05_putCourseShouldCreateCourseAndReturn201() {
        String payload = "{\"name\":\"Arquitectura Cloud & DevOps\",\"duration\":\"12 semanas\"}";

        given()
            .contentType(ContentType.JSON)
            .body(payload)
        .when()
            .put("/courses/{id}", createdCourseId)
        .then()
            .statusCode(201)
            .time(lessThan(MAX_RESPONSE_TIME_MS));
    }

    @Test
    @Order(6)
    void api06_getCreatedCourseShouldReturnBusinessFields() {
        given()
            .accept(ContentType.JSON)
        .when()
            .get("/courses/{id}", createdCourseId)
        .then()
            .statusCode(200)
            .time(lessThan(MAX_RESPONSE_TIME_MS))
            .body("id", equalTo(createdCourseId))
            .body("name", equalTo("Arquitectura Cloud & DevOps"))
            .body("duration", equalTo("12 semanas"));
    }

    @Test
    @Order(7)
    void api07_getNonExistentCourseAndCoursesCounterShouldMatchContract() {
        given()
            .accept(ContentType.JSON)
        .when()
            .get("/courses/{id}", UUID.randomUUID().toString())
        .then()
            .statusCode(404)
            .time(lessThan(MAX_RESPONSE_TIME_MS));

        given()
            .accept(ContentType.JSON)
        .when()
            .get("/courses-counter")
        .then()
            .statusCode(200)
            .time(lessThan(MAX_RESPONSE_TIME_MS))
            .body("total", notNullValue())
            .body("total", greaterThanOrEqualTo(0));
    }
}
