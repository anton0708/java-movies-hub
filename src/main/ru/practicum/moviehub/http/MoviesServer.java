package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpServer;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class MoviesServer {
    private final HttpServer server;
    private final MoviesStore store;

    public MoviesServer() {
        this(new MoviesStore(), 8080);
    }

    public MoviesServer(MoviesStore store, int port) {
        this.store = store;
        try {
            Gson gson = new GsonBuilder()
                    .create();

            server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/movies", new MoviesHandler(gson, store));
            server.setExecutor(Executors.newFixedThreadPool(4));
        } catch (IOException e) {
            throw new RuntimeException("Не удалось создать HTTP-сервер", e);
        }
    }

    public MoviesStore getStore() {
        return store;
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }
}