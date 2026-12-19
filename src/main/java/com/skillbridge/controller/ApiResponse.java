package com.skillbridge.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What a controller returns: an HTTP status, a body that Jackson turns into JSON, and optional cookies. */
public class ApiResponse {

    private final int status;
    private final Object body;
    private final List<String> cookies = new ArrayList<>();

    public ApiResponse(int status, Object body) {
        this.status = status;
        this.body = body;
    }

    public static ApiResponse ok(Object body) {
        return new ApiResponse(200, body);
    }

    public static ApiResponse created(Object body) {
        return new ApiResponse(201, body);
    }

    public static ApiResponse message(String text) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", text);
        return new ApiResponse(200, body);
    }

    public static ApiResponse error(int status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", message);
        body.put("status", status);
        return new ApiResponse(status, body);
    }

    public ApiResponse withCookie(String cookie) {
        cookies.add(cookie);
        return this;
    }

    public int getStatus() {
        return status;
    }

    public Object getBody() {
        return body;
    }

    public List<String> getCookies() {
        return cookies;
    }
}
