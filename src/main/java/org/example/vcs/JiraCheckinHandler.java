package org.example.vcs;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vcs.CheckinProjectPanel;
import com.intellij.openapi.vcs.checkin.CheckinHandler;
import com.intellij.openapi.vcs.ui.RefreshableOnComponent;
import org.example.config.JiraSettings;
import org.example.jira.JiraApiClient;
import org.example.jira.JiraIssue;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JiraCheckinHandler extends CheckinHandler {
    private static final Logger LOG = Logger.getInstance(JiraCheckinHandler.class);
    private static final Pattern JIRA_ISSUE_PATTERN = Pattern.compile("([A-Z]+\\-\\d+)", Pattern.CASE_INSENSITIVE);

    private final CheckinProjectPanel panel;
  //  private final JiraApiClient jiraClient;
    private JCheckBox enableValidationCheckbox;

    public JiraCheckinHandler(CheckinProjectPanel panel) {
        this.panel = panel;
        //this.jiraClient = new JiraApiClient();
    }

    @Override
    public @Nullable RefreshableOnComponent getBeforeCheckinConfigurationPanel() {
        JiraSettings settings = JiraSettings.getInstance();
        enableValidationCheckbox = new JCheckBox("Validate Jira story status", settings.enableValidation);

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        panel.add(enableValidationCheckbox);

        return new RefreshableOnComponent() {
            @Override
            public JComponent getComponent() {
                return panel;
            }

            @Override
            public void refresh() {
            }

            @Override
            public void saveState() {
                settings.enableValidation = enableValidationCheckbox.isSelected();
            }

            @Override
            public void restoreState() {
                enableValidationCheckbox.setSelected(settings.enableValidation);
            }
        };
    }

    @Override
    public ReturnResult beforeCheckin() {
        JiraSettings settings = JiraSettings.getInstance();

        if (!settings.enableValidation || !enableValidationCheckbox.isSelected()) {
            return ReturnResult.COMMIT;
        }

        String commitMessage = panel.getCommitMessage();
        List<String> jiraIssues = extractJiraIssues(commitMessage);

        if (jiraIssues.isEmpty()) {
            int result = Messages.showYesNoDialog(
                    "No Jira issue found in commit message. Continue anyway?",
                    "Jira Validation",
                    Messages.getWarningIcon()
            );
            return result == Messages.YES ? ReturnResult.COMMIT : ReturnResult.CANCEL;
        }

        return validateJiraIssues(jiraIssues, settings);
    }

    private List<String> extractJiraIssues(String commitMessage) {
        List<String> issues = new ArrayList<>();
        Matcher matcher = JIRA_ISSUE_PATTERN.matcher(commitMessage);

        while (matcher.find()) {
            String issue = matcher.group(1).toUpperCase();
            if (!issues.contains(issue)) {
                issues.add(issue);
            }
        }

        return issues;
    }

    private ReturnResult validateJiraIssues(List<String> jiraIssues, JiraSettings settings) {
        final boolean[] validationPassed = {true};
        final StringBuilder errorMessage = new StringBuilder();

        JiraApiClient jiraClient = new JiraApiClient(settings);

        ProgressManager.getInstance().run(new Task.Modal(panel.getProject(), "Validating Jira Issues", true) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                indicator.setIndeterminate(false);

                for (int i = 0; i < jiraIssues.size(); i++) {
                    if (indicator.isCanceled()) {
                        validationPassed[0] = false;
                        return;
                    }

                    String issueKey = jiraIssues.get(i);
                    indicator.setFraction((double) i / jiraIssues.size());
                    indicator.setText("Validating " + issueKey + "...");

                    try {
                        CompletableFuture<JiraIssue> future = jiraClient.getIssue(issueKey);
                        JiraIssue issue = future.get(); // This will block, but we're in a background task

                        if (!validateIssue(issue, settings, errorMessage)) {
                            validationPassed[0] = false;
                        }
                    } catch (Exception e) {
                        LOG.warn("Failed to validate Jira issue: " + issueKey, e);
                        errorMessage.append("Failed to validate ").append(issueKey).append(": ").append(e.getMessage()).append("\n");
                        validationPassed[0] = false;
                    }
                }

                indicator.setFraction(1.0);
                indicator.setText("Validation complete");
            }
        });

        if (!validationPassed[0]) {
            Messages.showErrorDialog(
                    "Jira validation failed:\n\n" + errorMessage.toString(),
                    "Commit Rejected"
            );
            return ReturnResult.CANCEL;
        }

        return ReturnResult.COMMIT;
    }

    private boolean validateIssue(JiraIssue issue, JiraSettings settings, StringBuilder errorMessage) {
        boolean isValid = true;

        // Check if assigned to current user
        if (!issue.isAssignedTo(settings.username)) {
            errorMessage.append(String.format("Issue %s is not assigned to you (assigned to: %s)\n",
                    issue.getKey(), issue.getAssignee() != null ? issue.getAssignee() : "Unassigned"));
            isValid = false;
        }

        // Check if status is "In Progress"
        if (!issue.isInProgress()) {
            errorMessage.append(String.format("Issue %s is not in 'In Progress' status (current status: %s)\n",
                    issue.getKey(), issue.getStatus()));
            isValid = false;
        }

        return isValid;
    }

    @Override
    public void checkinSuccessful() {
        // Clean up resources after successful commit

    }

    @Override
    public void checkinFailed(List<com.intellij.openapi.vcs.VcsException> exception) {
        // Clean up resources after failed commit

    }
}