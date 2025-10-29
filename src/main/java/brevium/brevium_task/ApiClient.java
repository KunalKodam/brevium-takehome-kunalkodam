package brevium.brevium_task;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.net.URI;
import java.net.http.*;
import java.util.*;

public class ApiClient {

    private final HttpClient http;
    private final String baseUrl;
    private final String token;
    private final String tokenQueryName;

    /** date time not working until this was added */
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public ApiClient(HttpClient http, String baseUrl, String token, String tokenQueryName) {
        this.http = http;
        this.baseUrl = baseUrl;
        this.token = token;
        this.tokenQueryName = tokenQueryName;
    }

   
    /**Method to Start the scheduling process */
    public List<Map<String, Object>> fetchInitialSchedule() throws Exception {
        String url = withToken(baseUrl + "/api/Scheduling/Start");
        return fetchList("POST", url);
    }

    /** method to fetch all apointment requests */
    public List<Map<String, Object>> fetchAllRequests() throws Exception {
        List<Map<String, Object>> result = new ArrayList<>();
        while (true) {
            String url = withToken(baseUrl + "/api/Scheduling/AppointmentRequest");
            Map<String, Object> req = fetchOne("GET", url);
            if (req == null || req.isEmpty()) break;
            result.add(req);
        }
        return result;
    }

    /** method to post a confirmed appointment to the Scheduling API */
    public void postAppointment(Map<String, Object> appointment) throws Exception {
        String url = withToken(baseUrl + "/api/Scheduling/Schedule");
        String json = MAPPER.writeValueAsString(appointment);  // ✅ uses updated mapper
        postJson(url, json);
    }

   
    /** for internal token*/
    private String withToken(String url) {
        String sep = url.contains("?") ? "&" : "?";
        return url + sep + tokenQueryName + "=" + token;
    }

    private String fetch(String method, String url) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .header("Accept", "application/json");

        if ("POST".equalsIgnoreCase(method)) {
            builder.header("Content-Type", "application/json");
            builder.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            builder.GET();
        }

        HttpResponse<String> resp = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        logHttp(method, url, resp);

        int code = resp.statusCode();
        if (code == 204) return null;
        if (code != 200) throw new RuntimeException("Non-200 from " + url + ": " + code);

        String body = resp.body();
        return (body == null || body.isBlank()) ? null : body;
    }

    private List<Map<String, Object>> fetchList(String method, String url) throws Exception {
        String body = fetch(method, url);
        if (body == null) return new ArrayList<>();

        try {
            return new ArrayList<>(MAPPER.readValue(body, new TypeReference<List<Map<String, Object>>>() {}));
        } catch (Exception e) {
            Map<String, Object> single = MAPPER.readValue(body, new TypeReference<Map<String, Object>>() {});
            if (single == null || single.isEmpty()) return new ArrayList<>();
            return new ArrayList<>(List.of(single));
        }
    }

    private Map<String, Object> fetchOne(String method, String url) throws Exception {
        String body = fetch(method, url);
        if (body == null) return null;

        try {
            return MAPPER.readValue(body, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            List<Map<String, Object>> list = MAPPER.readValue(body, new TypeReference<List<Map<String, Object>>>() {});
            return (list == null || list.isEmpty()) ? null : list.get(0);
        }
    }

    private void postJson(String url, String json) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        logHttp("POST", url, resp);

        if (resp.statusCode() >= 300) {
            throw new RuntimeException("POST failed " + resp.statusCode() + ": " + sanitize(resp.body()));
        }
    }

    private static void logHttp(String method, String url, HttpResponse<String> resp) {
        System.out.printf("[%s] %s -> %d%n", method, url, resp.statusCode());
        String body = resp.body();
        if (body != null && !body.isBlank()) {
            System.out.println("[BODY PREVIEW] " + sanitize(body));
        }
    }

    private static String sanitize(String s) {
        return s.replaceAll("[\\r\\n]+", " ").substring(0, Math.min(250, s.length()));
    }
}
