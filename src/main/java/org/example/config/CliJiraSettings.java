package org.example.config;

public class CliJiraSettings {
    public String jiraUrl;
    public String username;
    public String apiToken;
    public String projectKey;

    public static CliJiraSettings getFromUserInput() {
        java.util.Scanner scanner = new java.util.Scanner(System.in);
        CliJiraSettings settings = new CliJiraSettings();

        System.out.print("Enter Jira URL: ");
        settings.jiraUrl = scanner.nextLine().trim();

        System.out.print("Enter Username: ");
        settings.username = scanner.nextLine().trim();

        System.out.print("Enter API Token: ");
        settings.apiToken = scanner.nextLine().trim();

        System.out.print("Enter Project Key: ");
        settings.projectKey = scanner.nextLine().trim();

        return settings;
    }
}