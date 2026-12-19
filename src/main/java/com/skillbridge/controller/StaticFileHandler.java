package com.skillbridge.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Serves the HTML/CSS/JS frontend from src/main/resources/web (packaged inside the jar).
 * "/" serves index.html and "/dashboard" serves dashboard.html.
 */
public class StaticFileHandler implements HttpHandler {

    private static final String ROOT = "/web";
    private static final Map<String, String> TYPES = new HashMap<>();

    static {
        TYPES.put("html", "text/html; charset=utf-8");
        TYPES.put("css", "text/css; charset=utf-8");
        TYPES.put("js", "application/javascript; charset=utf-8");
        TYPES.put("json", "application/json; charset=utf-8");
        TYPES.put("svg", "image/svg+xml");
        TYPES.put("png", "image/png");
        TYPES.put("jpg", "image/jpeg");
        TYPES.put("ico", "image/x-icon");
        TYPES.put("webp", "image/webp");
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            if (!method.equals("GET") && !method.equals("HEAD")) {
                send(exchange, 405, "text/plain; charset=utf-8", "Method not allowed".getBytes());
                return;
            }
            String path = exchange.getRequestURI().getPath();
            if (path.contains("..") || path.contains("\\")) {
                send(exchange, 400, "text/plain; charset=utf-8", "Bad path".getBytes());
                return;
            }
            if (path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            } else if (path.endsWith("/")) {
                path = path + "index.html";
            } else if (!path.substring(path.lastIndexOf('/')).contains(".")) {
                path = path + ".html"; // pretty URLs: /dashboard -> /dashboard.html
            }
            byte[] content = load(path);
            if (content == null) {
                byte[] notFound = load("/404.html");
                send(exchange, 404, TYPES.get("html"), notFound != null ? notFound : "Not found".getBytes());
                return;
            }
            String ext = path.substring(path.lastIndexOf('.') + 1).toLowerCase();
            send(exchange, 200, TYPES.getOrDefault(ext, "application/octet-stream"), content);
        } finally {
            exchange.close();
        }
    }

    private byte[] load(String path) throws IOException {
        try (InputStream in = StaticFileHandler.class.getResourceAsStream(ROOT + path)) {
            return in == null ? null : in.readAllBytes();
        }
    }

    private void send(HttpExchange exchange, int status, String type, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        boolean head = exchange.getRequestMethod().equals("HEAD");
        exchange.sendResponseHeaders(status, head ? -1 : body.length);
        if (!head) {
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        }
    }
}
