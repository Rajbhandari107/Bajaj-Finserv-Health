import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;

public class QuizLeaderboard {

    static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    static final String REG_NO = "RA2311026011107";
    static final int POLLS = 10;
    static final int DELAY_MS = 5000;

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        Set<String> seen = new HashSet<>();
        Map<String, Integer> scores = new LinkedHashMap<>();

        System.out.println("Quiz Leaderboard System");
        System.out.println("regNo: " + REG_NO);
        System.out.println("Polling " + POLLS + " times with " + (DELAY_MS / 1000) + "s delay\n");

        for (int i = 0; i < POLLS; i++) {
            String url = BASE_URL + "/quiz/messages?regNo=" + REG_NO + "&poll=" + i;
            System.out.println("[Poll " + i + "] GET " + url);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
            String body = res.body();
            System.out.println("[Poll " + i + "] Response: " + body);

            // JSON parsin-------------------------
            // Extracted events array content
            int eventsStart = body.indexOf("\"events\"");
            if (eventsStart == -1) {
                System.out.println("[Poll " + i + "] No events found, skipping.");
            } else {
                int arrStart = body.indexOf('[', eventsStart);
                int arrEnd = body.lastIndexOf(']');
                String eventsJson = body.substring(arrStart + 1, arrEnd).trim();

                int newCount = 0, dupCount = 0;

                // Split individual event objects by "}," or "}"
                String[] rawEvents = eventsJson.split("\\},?\\s*\\{");
                for (String raw : rawEvents) {
                    raw = raw.replaceAll("[\\{\\}]", "").trim();
                    if (raw.isEmpty())
                        continue;

                    String roundId = extractValue(raw, "roundId");
                    String participant = extractValue(raw, "participant");
                    String scoreStr = extractValue(raw, "score");

                    if (roundId == null || participant == null || scoreStr == null)
                        continue;

                    String key = roundId + "|" + participant;
                    if (seen.contains(key)) {
                        dupCount++;
                        continue;
                    }
                    seen.add(key);
                    int score = Integer.parseInt(scoreStr.trim());
                    scores.merge(participant, score, Integer::sum);
                    newCount++;
                }
                System.out.println("[Poll " + i + "] New: " + newCount + ", Duplicates skipped: " + dupCount);
            }

            if (i < POLLS - 1) {
                System.out.println("[Poll " + i + "] Waiting " + (DELAY_MS / 1000) + "s...\n");
                Thread.sleep(DELAY_MS);
            }
        }

        // Sorted leaderboard by totalScore descending
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(scores.entrySet());
        entries.sort((a, b) -> b.getValue() - a.getValue());

        int grandTotal = entries.stream().mapToInt(Map.Entry::getValue).sum();
        System.out.println("Leaderboard");
        for (int i = 0; i < entries.size(); i++) {
            System.out.println((i + 1) + ". " + entries.get(i).getKey() + " — " + entries.get(i).getValue() + " pts");
        }
        System.out.println("Total Score (all users): " + grandTotal);

        // Built the leaderboard JSON manually
        StringBuilder lb = new StringBuilder("[");
        for (int i = 0; i < entries.size(); i++) {
            lb.append("{\"participant\":\"").append(entries.get(i).getKey())
                    .append("\",\"totalScore\":").append(entries.get(i).getValue()).append("}");
            if (i < entries.size() - 1)
                lb.append(",");
        }
        lb.append("]");

        String submitBody = "{\"regNo\":\"" + REG_NO + "\",\"leaderboard\":" + lb + "}";

        System.out.println("\n[Submit] POST " + BASE_URL + "/quiz/submit");
        System.out.println("[Submit] Payload: " + submitBody);

        HttpRequest submitReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/quiz/submit"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(submitBody))
                .build();

        HttpResponse<String> submitRes = client.send(submitReq, HttpResponse.BodyHandlers.ofString());
        System.out.println("\n[Submit] Response: " + submitRes.body());
    }

    // Extracted value for a given key from a flat JSON fragment like: "key":"val"
    // or "key":123
    static String extractValue(String json, String key) {
        //
        String search = "\"" + key + "\"";
        int idx = json.indexOf(search);
        if (idx == -1)
            return null;
        int colon = json.indexOf(':', idx + search.length());
        if (colon == -1)
            return null;
        String rest = json.substring(colon + 1).trim();
        if (rest.startsWith("\"")) {
            int end = rest.indexOf('"', 1);
            return rest.substring(1, end);
        } else {
            StringBuilder sb = new StringBuilder();
            for (char c : rest.toCharArray()) {
                if (Character.isDigit(c) || c == '-')
                    sb.append(c);
                else
                    break;
            }
            return sb.toString();
        }
    }
}
