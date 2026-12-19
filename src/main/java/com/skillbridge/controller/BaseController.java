package com.skillbridge.controller;

import com.skillbridge.config.AppContext;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.exceptions.StorageException;
import com.skillbridge.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Template for every API controller (abstraction + polymorphism).
 *
 * {@link #handle} is the same for all controllers: build the request, call the subclass's
 * {@link #route}, turn exceptions into JSON errors, write the response. Each subclass only
 * overrides {@code route} with its own endpoints.
 */
public abstract class BaseController implements HttpHandler {

    protected final AppContext app;
    private final String basePath;

    protected BaseController(AppContext app, String basePath) {
        this.app = app;
        this.basePath = basePath;
    }

    public String getBasePath() {
        return basePath;
    }

    /** Subclasses return a response, or null if no endpoint matched. */
    protected abstract ApiResponse route(ApiRequest request) throws SkillBridgeException;

    @Override
    public final void handle(HttpExchange exchange) throws IOException {
        ApiResponse response;
        try {
            ApiRequest request = new ApiRequest(exchange, basePath, app.getSessionManager());
            response = route(request);
            if (response == null) {
                response = ApiResponse.error(404, "No endpoint for " + request.getMethod() + " " + request.getPath());
            }
        } catch (SkillBridgeException e) {
            response = ApiResponse.error(e.getStatusCode(), e.getMessage()); // polymorphic status code
        } catch (StorageException e) {
            System.err.println("[storage] " + e.getMessage());
            response = ApiResponse.error(500, "The server could not save or load data. " + e.getMessage());
        } catch (RuntimeException e) {
            System.err.println("[error] " + exchange.getRequestMethod() + " " + exchange.getRequestURI() + ": " + e);
            e.printStackTrace();
            response = ApiResponse.error(500, "Unexpected server error. Please try again.");
        }
        try {
            write(exchange, response);
        } finally {
            exchange.close();
        }
    }

    private void write(HttpExchange exchange, ApiResponse response) throws IOException {
        byte[] bytes = JsonUtil.MAPPER.writeValueAsBytes(response.getBody());
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        for (String cookie : response.getCookies()) {
            exchange.getResponseHeaders().add("Set-Cookie", cookie);
        }
        exchange.sendResponseHeaders(response.getStatus(), bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
