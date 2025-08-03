package org.example.jira;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.intellij.openapi.diagnostic.Logger;
import okhttp3.*;
import org.example.config.JiraSettings;

import java.io.IOException;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;

public class JiraApiClient {
    private static final Logger LOG = Logger.getInstance(JiraApiClient.class);
    private final OkHttpClient httpClient;
    private final Gson gson;
    private final JiraSettings settings;
    public JiraApiClient(JiraSettings settings) {
        this.httpClient = new OkHttpClient();
        this.gson = new Gson();
        this.settings = settings;
    }

    public CompletableFuture<JiraIssue> getIssue(String issueKey) {


        if (settings.jiraUrl.isEmpty() || settings.username.isEmpty() || settings.apiToken.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalStateException("Jira configuration is incomplete"));
        }

        String url = settings.jiraUrl + "/rest/api/2/issue/" + issueKey + "?fields=assignee,status,summary";

        String credentials = settings.username + ":" + settings.apiToken;
        String basicAuth = "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes());

        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", basicAuth)
                .header("Accept", "application/json")
                .build();

        return CompletableFuture.supplyAsync(() -> {
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    throw new IOException("Failed to fetch issue: " + response.code() + " " + response.message());
                }

                String responseBody = response.body().string();
                JsonObject jsonResponse = gson.fromJson(responseBody, JsonObject.class);

                return parseJiraIssue(jsonResponse);
            } catch (IOException e) {
                LOG.error("Error fetching Jira issue: " + issueKey, e);
                throw new RuntimeException("Failed to fetch Jira issue: " + e.getMessage(), e);
            }
        });
    }

    private JiraIssue parseJiraIssue(JsonObject jsonObject) {
        JsonObject fields = jsonObject.getAsJsonObject("fields");

        String key = jsonObject.get("key").getAsString();
        String summary = fields.get("summary").getAsString();

        // Parse status
        JsonObject statusObj = fields.getAsJsonObject("status");
        String status = statusObj.get("name").getAsString();

        // Parse assignee - handle both username and displayName fields
        String assignee = null;
        if (fields.has("assignee") && !fields.get("assignee").isJsonNull()) {
            JsonObject assigneeObj = fields.getAsJsonObject("assignee");
            // Try different fields that might contain the username
            if (assigneeObj.has("name") && !assigneeObj.get("name").isJsonNull()) {
                assignee = assigneeObj.get("name").getAsString();
            } else if (assigneeObj.has("accountId") && !assigneeObj.get("accountId").isJsonNull()) {
                assignee = assigneeObj.get("accountId").getAsString();
            } else if (assigneeObj.has("emailAddress") && !assigneeObj.get("emailAddress").isJsonNull()) {
                assignee = assigneeObj.get("emailAddress").getAsString();
            }
        }

        return new JiraIssue(key, summary, status, assignee);
    }

    public void close() {
        httpClient.dispatcher().executorService().shutdown();
        httpClient.connectionPool().evictAll();
    }
}
