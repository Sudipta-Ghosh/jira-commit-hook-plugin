package org.example.config;

import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.util.NlsContexts;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;
import javax.swing.*;
import java.awt.*;
public class JiraConfigurable implements Configurable {
    private JPanel mainPanel;
    private JTextField jiraUrlField;
    private JTextField usernameField;
    private JPasswordField apiTokenField;
    private JTextField projectKeyField;
    private JCheckBox enableValidationCheckBox;
    @Nls(capitalization = Nls.Capitalization.Title)
    @Override
    public @NlsContexts.ConfigurableName String getDisplayName() {
        return "Jira Commit Hook";
    }
    @Override
    public @Nullable JComponent createComponent() {
        mainPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        // Enable validation checkbox
        enableValidationCheckBox = new JCheckBox("Enable Jira validation on commit");
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(5, 5, 10, 5);
        mainPanel.add(enableValidationCheckBox, gbc);
        // Jira URL
        gbc.gridwidth = 1; gbc.gridy = 1;
        mainPanel.add(new JLabel("Jira URL:"), gbc);
        jiraUrlField = new JTextField(30);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(jiraUrlField, gbc);
        // Username
        gbc.gridx = 0; gbc.gridy = 2; gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(new JLabel("Username:"), gbc);
        usernameField = new JTextField(30);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(usernameField, gbc);
        // API Token
        gbc.gridx = 0; gbc.gridy = 3; gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(new JLabel("API Token:"), gbc);
        apiTokenField = new JPasswordField(30);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(apiTokenField, gbc);
        // Project Key
        gbc.gridx = 0; gbc.gridy = 4; gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(new JLabel("Project Key:"), gbc);
        projectKeyField = new JTextField(30);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(projectKeyField, gbc);
        return mainPanel;
    }
    @Override
    public boolean isModified() {
        JiraSettings settings = JiraSettings.getInstance();
        return !jiraUrlField.getText().equals(settings.jiraUrl) ||
                !usernameField.getText().equals(settings.username) ||
                !new String(apiTokenField.getPassword()).equals(settings.apiToken) ||
                !projectKeyField.getText().equals(settings.projectKey) ||
                enableValidationCheckBox.isSelected() != settings.enableValidation;
    }
    @Override
    public void apply() throws ConfigurationException {
        JiraSettings settings = JiraSettings.getInstance();
        settings.jiraUrl = jiraUrlField.getText().trim();
        settings.username = usernameField.getText().trim();
        settings.apiToken = new String(apiTokenField.getPassword());
        settings.projectKey = projectKeyField.getText().trim();
        settings.enableValidation = enableValidationCheckBox.isSelected();
    }
    @Override
    public void reset() {
        JiraSettings settings = JiraSettings.getInstance();
        jiraUrlField.setText(settings.jiraUrl);
        usernameField.setText(settings.username);
        apiTokenField.setText(settings.apiToken);
        projectKeyField.setText(settings.projectKey);
        enableValidationCheckBox.setSelected(settings.enableValidation);
    }
}



