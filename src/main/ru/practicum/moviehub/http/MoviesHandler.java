package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.model.MovieRequest;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

public class MoviesHandler extends BaseHttpHandler {
    private final MoviesStore store;

    public MoviesHandler(Gson gson, MoviesStore store) {
        super(gson);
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
            req = gson.fromJson(body, MovieRequest.class);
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

        List<String> details = validate(req);   // ← вызов вынесенного метода
        if (!details.isEmpty()) {
            sendJson(ex, 422, new ErrorResponse("Ошибка валидации", details));
            return;
        }

        Movie created = store.add(req.getTitle(), req.getYear());
        sendJson(ex, 201, created);
    }

    private List<String> validate(MovieRequest req) {
        List<String> details = new ArrayList<>();

        String title = req.getTitle();
        if (title == null || title.isEmpty()) {
            details.add("название не должно быть пустым");
        } else if (title.length() > 100) {
            details.add("название не должно превышать 100 символов");
        }

        Integer year = req.getYear();
        int currentYear = Year.now().getValue();
        if (year == null || year < 1888 || year > currentYear + 1) {
            details.add("год должен быть между 1888 и " + (currentYear + 1));
        }

        return details;
    }
}