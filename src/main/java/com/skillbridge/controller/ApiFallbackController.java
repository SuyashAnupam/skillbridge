package com.skillbridge.controller;

import com.skillbridge.config.AppContext;

/** Catches any /api/... path no other controller handles and answers with a JSON 404. */
public class ApiFallbackController extends BaseController {

    public ApiFallbackController(AppContext app) {
        super(app, "/api");
    }

    @Override
    protected ApiResponse route(ApiRequest request) {
        return null; // BaseController turns null into a 404 JSON error
    }
}
