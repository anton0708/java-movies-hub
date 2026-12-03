package ru.practicum.moviehub.http;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MoviesApiTest {
    private static final String BASE = "http://localhost:8080";
    private static MoviesServer server;
    private static HttpClient client;

    @BeforeAll
    static void beforeAll() {
        server = new MoviesServer();
        server.start();
        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    @AfterAll
    static void afterAll() {
        server.stop();
    }

    @BeforeEach
    void beforeEach() {
        server.getStore().clear();
    }


    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .GET()
                .uri(URI.create(BASE + path))
                .build();
        return client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> post(String path, String body, String contentType)
            throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .header("Content-Type", contentType)
                .uri(URI.create(BASE + path))
                .build();
        return client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }


    @Test
    void getMovies_whenEmpty_returnsEmptyArray() throws Exception {
        HttpResponse<String> resp = get("/movies");
        assertEquals(200, resp.statusCode());
        assertEquals("[]", resp.body());
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""));
    }


    @Test
    void postMovie_validData_returns201() throws Exception {
        HttpResponse<String> resp = post("/movies",
                "{\"title\":\"Inception\",\"year\":2010}",
                "application/json");

        assertEquals(201, resp.statusCode());
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""));

        JsonObject body = JsonParser.parseString(resp.body()).getAsJsonObject();
        assertTrue(body.has("id"), "в ответе должно быть поле id");
        assertEquals("Inception", body.get("title").getAsString());
        assertEquals(2010, body.get("year").getAsInt());
    }

    @Test
    void postMovie_emptyTitle_returns422() throws Exception {
        HttpResponse<String> resp = post("/movies",
                "{\"title\":\"\",\"year\":2010}",
                "application/json");

        assertEquals(422, resp.statusCode());
        JsonObject body = JsonParser.parseString(resp.body()).getAsJsonObject();
        assertEquals("Ошибка валидации", body.get("error").getAsString());
        assertTrue(body.has("details"));
        assertTrue(body.getAsJsonArray("details").size() > 0);
    }

    @Test
    void postMovie_tooLongTitle_returns422() throws Exception {
        String longTitle = "a".repeat(101);
        HttpResponse<String> resp = post("/movies",
                "{\"title\":\"" + longTitle + "\",\"year\":2010}",
                "application/json");

        assertEquals(422, resp.statusCode());
        JsonObject body = JsonParser.parseString(resp.body()).getAsJsonObject();
        assertEquals("Ошибка валидации", body.get("error").getAsString());
        assertTrue(body.getAsJsonArray("details").size() > 0);
    }

    @Test
    void postMovie_yearTooEarly_returns422() throws Exception {
        HttpResponse<String> resp = post("/movies",
                "{\"title\":\"Old\",\"year\":1800}",
                "application/json");

        assertEquals(422, resp.statusCode());
        JsonObject body = JsonParser.parseString(resp.body()).getAsJsonObject();
        assertEquals("Ошибка валидации", body.get("error").getAsString());
    }

    @Test
    void postMovie_yearTooLate_returns422() throws Exception {
        int futureYear = Year.now().getValue() + 2;
        HttpResponse<String> resp = post("/movies",
                "{\"title\":\"Future\",\"year\":" + futureYear + "}",
                "application/json");

        assertEquals(422, resp.statusCode());
        JsonObject body = JsonParser.parseString(resp.body()).getAsJsonObject();
        assertEquals("Ошибка валидации", body.get("error").getAsString());
    }

    @Test
    void postMovie_wrongContentType_returns415() throws Exception {
        HttpResponse<String> resp = post("/movies",
                "{\"title\":\"X\",\"year\":2010}",
                "text/plain");

        assertEquals(415, resp.statusCode());
        JsonObject body = JsonParser.parseString(resp.body()).getAsJsonObject();
        assertTrue(body.has("error"));
    }

    @Test
    void postMovie_invalidJson_returns422() throws Exception {
        HttpResponse<String> resp = post("/movies",
                "not a json",
                "application/json");

        assertEquals(422, resp.statusCode());
        JsonObject body = JsonParser.parseString(resp.body()).getAsJsonObject();
        assertEquals("Ошибка валидации", body.get("error").getAsString());
    }
}