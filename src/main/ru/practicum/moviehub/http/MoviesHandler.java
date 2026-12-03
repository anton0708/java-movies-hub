package ru.practicum.moviehub.http;

import com.google.gson.JsonSyntaxException;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Json;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.model.MovieRequest;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

class MoviesHandler extends BaseHttpHandler {
    private final MoviesStore store;

    public MoviesHandler(MoviesStore store) {
        this.store = store;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        if ("GET".equalsIgnoreCase(method)) {
            sendJson(ex, 200, store.getAll());
        } else if ("POST".equalsIgnoreCase(method)) {
            handlePost(ex);
        } else {
            sendJson(ex, 405, new ErrorResponse("Метод не поддерживается"));
        }
    }

    private void handlePost(HttpExchange ex) throws IOException {
        String contentType = ex.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.toLowerCase().contains("application/json")) {
            sendJson(ex, 415, new ErrorResponse("Неподдерживаемый тип содержимого"));
            return;
        }

        String body;
        try (InputStream is = ex.getRequestBody()) {
            body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }

        MovieRequest req;
        try {
            req = Json.GSON.fromJson(body, MovieRequest.class);
        } catch (JsonSyntaxException e) {
            sendJson(ex, 422, new ErrorResponse("Ошибка валидации",
                    List.of("некорректный JSON")));
            return;
        }
        if (req == null) {
            sendJson(ex, 422, new ErrorResponse("Ошибка валидации",
                    List.of("некорректный JSON")));
            return;
        }

        // 4. Валидация
        List<String> details = new ArrayList<>();
        if (req.title == null || req.title.isEmpty()) {
            details.add("название не должно быть пустым");
        } else if (req.title.length() > 100) {
            details.add("название не должно превышать 100 символов");
        }
        int currentYear = Year.now().getValue();
        if (req.year == null || req.year < 1888 || req.year > currentYear + 1) {
            details.add("год должен быть между 1888 и " + (currentYear + 1));
        }

        if (!details.isEmpty()) {
            sendJson(ex, 422, new ErrorResponse("Ошибка валидации", details));
            return;
        }

        Movie created = store.add(req.title, req.year);
        sendJson(ex, 201, created);
    }
}