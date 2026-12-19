package com.skillbridge.controller;

import com.skillbridge.config.AppContext;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.util.JsonUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** GET /api/exchanges, PUT /api/exchanges/{id}/progress, PUT /api/exchanges/{id}/complete */
public class ExchangeController extends BaseController {

    public ExchangeController(AppContext app) {
        super(app, "/api/exchanges");
    }

    @Override
    protected ApiResponse route(ApiRequest req) throws SkillBridgeException {
        if (req.matches("GET")) {
            long me = req.requireUserId();
            List<Map<String, Object>> items = new ArrayList<>();
            for (LearningExchange e : app.getExchangeManager().getExchangesFor(me)) {
                items.add(view(e, me));
            }
            return ApiResponse.ok(Map.of("exchanges", items));
        }
        if (req.matches("PUT", "{id}", "progress")) {
            long me = req.requireUserId();
            String note = JsonUtil.text(req.jsonBodyOrEmpty(), "note");
            LearningExchange e = app.getExchangeManager().recordSession(req.idAt(0), me, note);
            return ApiResponse.ok(Map.of("exchange", view(e, me)));
        }
        if (req.matches("PUT", "{id}", "complete")) {
            long me = req.requireUserId();
            LearningExchange e = app.getExchangeManager().complete(req.idAt(0), me);
            return ApiResponse.ok(Map.of("exchange", view(e, me)));
        }
        return null;
    }

    private Map<String, Object> view(LearningExchange e, long me) {
        return Views.exchange(e, me, app.getUserManager(), app.getFeedbackService().hasReviewed(e.getId(), me));
    }
}
