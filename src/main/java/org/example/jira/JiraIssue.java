package org.example.jira;

public class JiraIssue {
    private final String key;
    private final String summary;
    private final String status;
    private final String assignee;

    public JiraIssue(String key, String summary, String status, String assignee) {
        this.key = key;
        this.summary = summary;
        this.status = status;
        this.assignee = assignee;
    }

    public String getKey() {
        return key;
    }

    public String getSummary() {
        return summary;
    }

    public String getStatus() {
        return status;
    }

    public String getAssignee() {
        return assignee;
    }

    public boolean isInProgress() {
        return "Work in progress".equalsIgnoreCase(status);
    }

    public boolean isAssignedTo(String username) {
        return username != null && username.equals(assignee);
    }

    @Override
    public String toString() {
        return String.format("%s: %s (Status: %s, Assignee: %s)", key, summary, status, assignee);
    }
}
