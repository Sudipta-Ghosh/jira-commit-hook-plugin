package org.example.config;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.util.xmlb.XmlSerializerUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Service
@State(name = "JiraSettings", storages = @Storage("jiraSettings.xml"))
public final class JiraSettings implements PersistentStateComponent<JiraSettings> {
    public String jiraUrl = "";
    public String username = "";
    public String apiToken = "";
    public boolean enableValidation = true;
    public String projectKey = "";


    @Override
    public @Nullable JiraSettings getState() {
        return this;
    }

    @Override
    public void loadState(@NotNull JiraSettings state) {
        XmlSerializerUtil.copyBean(state, this);
    }


    public static JiraSettings getInstance() {
        if (ApplicationManager.getApplication() != null) {
            return ApplicationManager.getApplication().getService(JiraSettings.class);
        } else {
            return new JiraSettings(); // fallback for standalone mode
        }
    }

}
