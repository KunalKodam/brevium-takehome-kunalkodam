package brevium.brevium_task;

import java.net.http.HttpClient;
import java.util.*;

public class App {

    public static void main(String[] args) throws Exception {
        Map<String, String> opt = parseArgs(args);

        String baseUrl = opt.getOrDefault("--baseUrl", "https://scheduling.interviews.brevium.com");
        String token = opt.getOrDefault("--token", "");
        boolean dryRun = opt.containsKey("--dryRun");
        String tokenQueryName = opt.getOrDefault("--tokenQueryName", "token");

        System.out.println("=== Brevium Scheduler ===");
        System.out.println("Base URL: " + baseUrl);
        System.out.println("Dry Run: " + dryRun);
        System.out.println("==========================");

        HttpClient http = HttpClient.newHttpClient();
        ApiClient api = new ApiClient(http, baseUrl, token, tokenQueryName);
        Scheduler scheduler = new Scheduler(api);

        // Step 1 - fetch existing schedule (POST /Start)
        List<Map<String, Object>> schedule = api.fetchInitialSchedule();

        // Step 2 - fetch all appointment requests (GET /AppointmentRequest)
        List<Map<String, Object>> requests = api.fetchAllRequests();

        // Step 3 - run scheduling logic
        scheduler.assignAppointments(schedule, requests, dryRun);
    }

    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].startsWith("--")) {
                if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                    map.put(args[i], args[i + 1]);
                    i++;
                } else {
                    map.put(args[i], "");
                }
            }
        }
        return map;
    }
}
