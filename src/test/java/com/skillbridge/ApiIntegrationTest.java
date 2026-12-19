package com.skillbridge;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillbridge.config.AppConfig;
import com.skillbridge.config.AppContext;
import com.skillbridge.config.DemoDataInitializer;
import com.skillbridge.config.WebServer;
import com.skillbridge.util.JsonUtil;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Starts the real HTTP server on a free port with demo data and calls the API over HTTP. */
public class ApiIntegrationTest {

    private static Path dir;
    private static AppContext app;
    private static WebServer server;
    private static String base;

    @BeforeClass
    public static void start() throws Exception {
        dir = TestSupport.tempDataDir();
        app = new AppContext(new AppConfig(0, dir, true));
        new DemoDataInitializer(app).seedIfEmpty();
        server = new WebServer(app, 0);
        server.start();
        base = "http://localhost:" + server.getPort();
    }

    @AfterClass
    public static void stop() throws Exception {
        server.stop();
        app.shutdown();
        TestSupport.deleteRecursively(dir);
    }

    private static HttpClient newClient() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
    }

    private static HttpResponse<String> call(HttpClient client, String method, String path, String json) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path));
        if (json == null) {
            b.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            b.header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(json));
        }
        return client.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static JsonNode json(HttpResponse<String> r) throws Exception {
        return JsonUtil.MAPPER.readTree(r.body());
    }

    private static HttpClient loggedIn(String email) throws Exception {
        HttpClient c = newClient();
        HttpResponse<String> r = call(c, "POST", "/api/auth/login", "{\"email\":\"" + email + "\",\"password\":\"Demo@123\"}");
        assertEquals(200, r.statusCode());
        return c;
    }

    @Test
    public void publicEndpointsAndStaticFilesWork() throws Exception {
        HttpClient c = newClient();
        HttpResponse<String> stats = call(c, "GET", "/api/stats", null);
        assertEquals(200, stats.statusCode());
        assertEquals(8, json(stats).get("students").asInt());
        assertTrue(json(stats).get("reciprocalPairs").asInt() >= 3);

        HttpResponse<String> index = call(c, "GET", "/", null);
        assertEquals(200, index.statusCode());
        assertTrue(index.body().contains("Someone Is Waiting To Learn Them"));
        assertEquals(200, call(c, "GET", "/dashboard", null).statusCode());
        assertEquals(200, call(c, "GET", "/css/styles.css", null).statusCode());
        assertEquals(404, call(c, "GET", "/api/does-not-exist", null).statusCode());
        assertEquals(404, call(c, "GET", "/no-such-page", null).statusCode());
    }

    @Test
    public void authenticationFlow() throws Exception {
        HttpClient c = newClient();
        assertEquals(401, call(c, "GET", "/api/auth/me", null).statusCode());
        assertEquals(false, json(call(c, "GET", "/api/auth/session", null)).get("authenticated").asBoolean());
        assertEquals(401, call(c, "POST", "/api/auth/login", "{\"email\":\"aarav@skillbridge.edu\",\"password\":\"nope\"}").statusCode());
        assertEquals(400, call(c, "POST", "/api/auth/login", "{not json").statusCode());

        HttpResponse<String> login = call(c, "POST", "/api/auth/login", "{\"email\":\"aarav@skillbridge.edu\",\"password\":\"Demo@123\"}");
        assertEquals(200, login.statusCode());
        assertTrue(login.headers().firstValue("Set-Cookie").orElse("").contains("HttpOnly"));
        assertTrue("password hash must never be sent", !login.body().contains("passwordHash"));

        HttpResponse<String> me = call(c, "GET", "/api/auth/me", null);
        assertEquals(200, me.statusCode());
        assertEquals("Aarav Sharma", json(me).get("user").get("name").asText());
        assertEquals(true, json(call(c, "GET", "/api/auth/session", null)).get("authenticated").asBoolean());

        assertEquals(200, call(c, "POST", "/api/auth/logout", null).statusCode());
        assertEquals(401, call(c, "GET", "/api/auth/me", null).statusCode());
    }

    @Test
    public void registrationValidatesInputAndPreventsDuplicates() throws Exception {
        HttpClient c = newClient();
        String ok = "{\"name\":\"New Student\",\"email\":\"new.student@college.edu\",\"password\":\"Passw0rd1\",\"department\":\"CSE\",\"academicYear\":1}";
        assertEquals(201, call(c, "POST", "/api/auth/register", ok).statusCode());
        assertEquals(200, call(c, "GET", "/api/auth/me", null).statusCode()); // logged in after registering

        HttpResponse<String> dup = call(newClient(), "POST", "/api/auth/register",
                "{\"name\":\"Dup\",\"email\":\"AARAV@skillbridge.edu\",\"password\":\"Passw0rd1\",\"department\":\"CSE\",\"academicYear\":1}");
        assertEquals(409, dup.statusCode());
        assertTrue(json(dup).get("error").asText().contains("already exists"));

        HttpResponse<String> weak = call(newClient(), "POST", "/api/auth/register",
                "{\"name\":\"Weak\",\"email\":\"weak@college.edu\",\"password\":\"short\",\"department\":\"CSE\",\"academicYear\":1}");
        assertEquals(400, weak.statusCode());
    }

    @Test
    public void matchesComeFromTheJavaEngineSortedByScore() throws Exception {
        HttpClient c = loggedIn("aarav@skillbridge.edu");
        JsonNode body = json(call(c, "GET", "/api/matches", null));
        JsonNode matches = body.get("matches");
        assertTrue(matches.size() > 0);
        assertEquals("Meera Iyer", matches.get(0).get("student").get("name").asText());
        assertEquals(75, matches.get(0).get("score").asInt());
        assertEquals("RECIPROCAL", matches.get(0).get("category").asText());
        for (int i = 1; i < matches.size(); i++) {
            assertTrue(matches.get(i - 1).get("score").asInt() >= matches.get(i).get("score").asInt());
        }
        JsonNode reciprocal = json(call(c, "GET", "/api/matches?category=RECIPROCAL", null)).get("matches");
        for (JsonNode m : reciprocal) {
            assertEquals("RECIPROCAL", m.get("category").asText());
        }
        assertEquals(401, call(newClient(), "GET", "/api/matches", null).statusCode());
    }

    @Test
    public void requestLifecycleOverHttp() throws Exception {
        HttpClient ishita = loggedIn("ishita@skillbridge.edu");
        HttpClient ananya = loggedIn("ananya@skillbridge.edu");
        long ananyaId = json(call(ananya, "GET", "/api/auth/me", null)).get("user").get("id").asLong();

        String body = "{\"receiverId\":" + ananyaId + ",\"requestedSkill\":\"Public Speaking\",\"message\":\"Help me prepare for my seminar\"}";
        HttpResponse<String> created = call(ishita, "POST", "/api/requests", body);
        assertEquals(201, created.statusCode());
        long requestId = json(created).get("request").get("id").asLong();
        assertEquals(409, call(ishita, "POST", "/api/requests", body).statusCode()); // duplicate

        assertEquals(403, call(ishita, "PUT", "/api/requests/" + requestId + "/accept", null).statusCode());
        HttpResponse<String> accepted = call(ananya, "PUT", "/api/requests/" + requestId + "/accept", null);
        assertEquals(200, accepted.statusCode());
        long exchangeId = json(accepted).get("exchange").get("id").asLong();
        assertEquals(409, call(ananya, "PUT", "/api/requests/" + requestId + "/reject", null).statusCode());

        assertEquals(200, call(ishita, "PUT", "/api/exchanges/" + exchangeId + "/progress", "{\"note\":\"Practised an intro\"}").statusCode());
        assertEquals(409, call(ishita, "POST", "/api/feedback", "{\"exchangeId\":" + exchangeId + ",\"rating\":5}").statusCode());
        assertEquals(200, call(ananya, "PUT", "/api/exchanges/" + exchangeId + "/complete", null).statusCode());
        assertEquals(400, call(ishita, "POST", "/api/feedback", "{\"exchangeId\":" + exchangeId + ",\"rating\":9}").statusCode());
        assertEquals(201, call(ishita, "POST", "/api/feedback", "{\"exchangeId\":" + exchangeId + ",\"rating\":5,\"comment\":\"Brilliant\"}").statusCode());
        assertEquals(409, call(ishita, "POST", "/api/feedback", "{\"exchangeId\":" + exchangeId + ",\"rating\":4}").statusCode());

        app.getNotificationService().flush();
        JsonNode notes = json(call(ananya, "GET", "/api/notifications", null));
        assertTrue(notes.get("unreadCount").asInt() >= 1);
    }

    @Test
    public void profileAndSkillEndpointsEnforceOwnership() throws Exception {
        HttpClient kabir = loggedIn("kabir@skillbridge.edu");
        JsonNode me = json(call(kabir, "GET", "/api/auth/me", null)).get("user");
        long kabirId = me.get("id").asLong();

        String update = "{\"name\":\"Kabir Mehta\",\"department\":\"Mechanical Engineering\",\"academicYear\":3,\"bio\":\"Updated bio\"}";
        assertEquals(200, call(kabir, "PUT", "/api/students/" + kabirId, update).statusCode());
        assertEquals(403, call(kabir, "PUT", "/api/students/1", update).statusCode());
        assertEquals(400, call(kabir, "PUT", "/api/students/" + kabirId,
                "{\"name\":\"Kabir\",\"department\":\"Mech\",\"academicYear\":12}").statusCode());

        HttpResponse<String> added = call(kabir, "POST", "/api/skills", "{\"name\":\"Drums\",\"category\":\"MUSIC\",\"proficiency\":\"BEGINNER\",\"type\":\"TEACH\"}");
        assertEquals(201, added.statusCode());
        long skillId = json(added).get("skill").get("id").asLong();
        assertEquals(400, call(kabir, "POST", "/api/skills", "{\"name\":\"drums\",\"category\":\"MUSIC\",\"proficiency\":\"BEGINNER\",\"type\":\"TEACH\"}").statusCode());
        assertEquals(400, call(kabir, "POST", "/api/skills", "{\"name\":\"Flute\",\"category\":\"NOT_A_CATEGORY\",\"proficiency\":\"BEGINNER\",\"type\":\"TEACH\"}").statusCode());
        assertEquals(200, call(kabir, "DELETE", "/api/skills/" + skillId, null).statusCode());
        assertEquals(400, call(kabir, "DELETE", "/api/skills/" + skillId, null).statusCode());

        HttpResponse<String> search = call(newClient(), "GET", "/api/students?q=photo&level=ADVANCED", null);
        assertEquals(200, search.statusCode());
        assertEquals("Rohan Verma", json(search).get("students").get(0).get("name").asText());
    }
}
