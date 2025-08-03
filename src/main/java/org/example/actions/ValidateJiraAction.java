package org.example.actions;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.ui.Messages;
import org.example.config.JiraSettings;
import org.example.jira.JiraApiClient;
import org.example.jira.JiraIssue;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.util.concurrent.CompletableFuture;

public class ValidateJiraAction extends AnAction {
    private static final Logger LOG = Logger.getInstance(ValidateJiraAction.class);

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        String issueKey = Messages.showInputDialog(
                e.getProject(),
                "Enter Jira issue key to validate:",
                "Validate Jira Story",
                Messages.getQuestionIcon()
        );

        if (issueKey == null || issueKey.trim().isEmpty()) {
            return;
        }

        issueKey = issueKey.trim().toUpperCase();
        JiraSettings settings = JiraSettings.getInstance();

        if (settings.jiraUrl.isEmpty() || settings.username.isEmpty() || settings.apiToken.isEmpty()) {
            Messages.showErrorDialog(
                    "Jira configuration is incomplete. Please configure Jira settings in File > Settings > Tools > Jira Commit Hook",
                    "Configuration Error"
            );
            return;
        }

        final String finalIssueKey = issueKey;
        ProgressManager.getInstance().run(new Task.Modal(e.getProject(), "Validating Jira Issue", true) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                indicator.setIndeterminate(true);
                indicator.setText("Fetching issue " + finalIssueKey + "...");

                JiraApiClient client = new JiraApiClient(settings);
                try {
                    CompletableFuture<JiraIssue> future = client.getIssue(finalIssueKey);
                    JiraIssue issue = future.get();

                    StringBuilder message = new StringBuilder();
                    message.append("Issue: ").append(issue.toString()).append("\n\n");

                    boolean isValid = true;
                    if (!issue.isAssignedTo(settings.username)) {
                        message.append("Not assigned to you (assigned to: ")
                                .append(issue.getAssignee() != null ? issue.getAssignee() : "Unassigned")
                                .append(")\n");
                        isValid = false;
                    } else {
                        message.append("✅ Assigned to you\n");
                    }

                    if (!issue.isInProgress()) {
                        message.append("Status is not 'In Progress' (current: ")
                                .append(issue.getStatus()).append(")\n");
                        isValid = false;
                    } else {
                        message.append("✅ Status is 'In Progress'\n");
                    }

                    final String finalMessage = message.toString();
                    final boolean finalIsValid = isValid;

                    SwingUtilities.invokeLater(() -> {
                        if (finalIsValid) {
                            Messages.showInfoMessage(finalMessage, "Validation Successful");
                        } else {
                            Messages.showWarningDialog(finalMessage, "Validation Failed");
                        }
                    });

                } catch (Exception ex) {
                    LOG.error("Failed to validate Jira issue: " + finalIssueKey, ex);
                    SwingUtilities.invokeLater(() ->
                            Messages.showErrorDialog(
                                    "Failed to validate issue: " + ex.getMessage(),
                                    "Validation Error"
                            )
                    );
                } finally {
                    client.close();
                }
            }
        });
    }
}
