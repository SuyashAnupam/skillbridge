package com.skillbridge.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.skillbridge.exceptions.AuthenticationException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.service.SessionManager;
import com.skillbridge.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A friendlier wrapper around {@link HttpExchange}: path segments, query parameters, JSON body and session. */
public class ApiRequest {

    private static final int MAX_BODY_BYTES = 64 * 1024;

    private final HttpExchange exchange;
    private final String method;
    private final List<String> segments;
    private final Map<String, String> query;
    private final String sessionToken;
    private final Long userId; // null when not logged in

    public ApiRequest(HttpExchange exchange, String basePath, SessionManager sessions) {
        this.exchange = exchange;
        this.method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();
        String rest = path.length() > basePath.length() ? path.substring(basePath.length()) : "";
        List<String> parts = new ArrayList<>();
        for (String part : rest.split("/")) {
            if (!part.isEmpty()) {
                parts.add(URLDecoder.decode(part, StandardCharsets.UTF_8));
            }
        }
        this.segments = Collections.unmodifiableList(parts);
        this.query = parseQuery(exchange.getRequestURI().getRawQuery());
        this.sessionToken = readCookie(SessionManager.COOKIE_NAME);
        Optional<Long> id = sessions.getUserId(sessionToken);
        this.userId = id.orElse(null);
    }

    /**
     * Route matching. Example: matches("PUT", "{id}", "accept") is true for PUT /api/requests/7/accept.
     * "{id}" (or any text in braces) matches any single segment.
     */
    public boolean matches(String expectedMethod, String... pattern) {
        if (!method.equals(expectedMethod) || pattern.length != segments.size()) {
            return false;
        }
        for (int i = 0; i < pattern.length; i++) {
            boolean wildcard = pattern[i].startsWith("{") && pattern[i].endsWith("}");
            if (!wildcard && !pattern[i].equals(segments.get(i))) {
                return false;
            }
        }
        return true;
    }

    public long idAt(int index) throws ValidationException {
        try {
            return Long.parseLong(segments.get(index));
        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            throw new ValidationException("Invalid id in URL.");
        }
    }

    public String query(String key) {
        String value = query.get(key);
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** Overload with a default value. */
    public String query(String key, String defaultValue) {
        String value = query(key);
        return value == null ? defaultValue : value;
    }

    public JsonNode jsonBody() throws ValidationException {
        try (InputStream in = exchange.getRequestBody()) {
            byte[] bytes = in.readNBytes(MAX_BODY_BYTES + 1);
            if (bytes.length > MAX_BODY_BYTES) {
                throw new ValidationException("Request body is too large.");
            }
            if (bytes.length == 0) {
                throw new ValidationException("Request body is empty.");
            }
            JsonNode node = JsonUtil.MAPPER.readTree(bytes);
            if (node == null || !node.isObject()) {
                throw new ValidationException("Request body must be a JSON object.");
            }
            return node;
        } catch (JsonProcessingException e) {
            throw new ValidationException("Request body is not valid JSON.");
        } catch (IOException e) {
            throw new ValidationException("Could not read request body.");
        }
    }

    /** For endpoints where a body is optional: returns an empty JSON object when nothing was sent. */
    public JsonNode jsonBodyOrEmpty() throws ValidationException {
        try {
            return jsonBody();
        } catch (ValidationException e) {
            if ("Request body is empty.".equals(e.getMessage())) {
                return JsonUtil.MAPPER.createObjectNode();
            }
            throw e;
        }
    }

    /** True when a proxy in front of the app (e.g. on Render) received the request over HTTPS. */
    public boolean isHttps() {
        String proto = exchange.getRequestHeaders().getFirst("X-Forwarded-Proto");
        return proto != null && proto.equalsIgnoreCase("https");
    }

    public boolean isLoggedIn() {
        return userId != null;
    }

    public Optional<Long> optionalUserId() {
        return Optional.ofNullable(userId);
    }

    public long requireUserId() throws AuthenticationException {
        if (userId == null) {
            throw new AuthenticationException("Please log in to continue.");
        }
        return userId;
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return exchange.getRequestURI().getPath();
    }

    public List<String> getSegments() {
        return segments;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    private String readCookie(String name) {
        List<String> headers = exchange.getRequestHeaders().get("Cookie");
        if (headers == null) {
            return null;
        }
        for (String header : headers) {
            // browsers send "a=1; b=2"; some HTTP clients send RFC 2965 style: $Version="1", a="1"
            for (String pair : header.split("[;,]")) {
                String[] kv = pair.trim().split("=", 2);
                if (kv.length == 2 && kv[0].trim().equals(name)) {
                    String value = kv[1].trim();
                    if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                        value = value.substring(1, value.length() - 1);
                    }
                    return value;
                }
            }
        }
        return null;
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) {
            return map;
        }
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            map.put(key, value);
        }
        return map;
    }
}
