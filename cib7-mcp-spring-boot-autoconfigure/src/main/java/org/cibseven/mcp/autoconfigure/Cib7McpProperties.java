package org.cibseven.mcp.autoconfigure;

import org.cibseven.mcp.core.model.RestResourceConfig;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration properties for the CIB Seven MCP plugin.
 */
@ConfigurationProperties(prefix = "cib7.mcp")
public class Cib7McpProperties {

    private boolean enabled = true;
    private String basePath = "/mcp";
    private String serverName = "cib7-mcp-server";
    private String serverVersion = "1.0.0";

    private final Db db = new Db();
    private final WriteOperations writeOperations = new WriteOperations();
    private final Logs logs = new Logs();
    private final Security security = new Security();
    private List<RestResourceConfig> resources = new ArrayList<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getBasePath() {
        return basePath;
    }

    public void setBasePath(String basePath) {
        this.basePath = basePath;
    }

    public String getServerName() {
        return serverName;
    }

    public void setServerName(String serverName) {
        this.serverName = serverName;
    }

    public String getServerVersion() {
        return serverVersion;
    }

    public void setServerVersion(String serverVersion) {
        this.serverVersion = serverVersion;
    }

    public Db getDb() {
        return db;
    }

    public WriteOperations getWriteOperations() {
        return writeOperations;
    }

    public Logs getLogs() {
        return logs;
    }

    public Security getSecurity() {
        return security;
    }

    public List<RestResourceConfig> getResources() {
        return resources;
    }

    public void setResources(List<RestResourceConfig> resources) {
        this.resources = resources;
    }

    /**
     * Database query settings.
     */
    public static class Db {

        private int maxResults = 100;

        public int getMaxResults() {
            return maxResults;
        }

        public void setMaxResults(int maxResults) {
            this.maxResults = maxResults;
        }
    }

    /**
     * Write operation settings.
     */
    public static class WriteOperations {

        private boolean enabled = false;
        private boolean requireConfirmation = true;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isRequireConfirmation() {
            return requireConfirmation;
        }

        public void setRequireConfirmation(boolean requireConfirmation) {
            this.requireConfirmation = requireConfirmation;
        }
    }

    /**
     * Log query settings.
     */
    public static class Logs {

        private int bufferSize = 2000;
        private int maxLines = 500;
        private String minLevel = "DEBUG";

        public int getBufferSize() {
            return bufferSize;
        }

        public void setBufferSize(int bufferSize) {
            this.bufferSize = bufferSize;
        }

        public int getMaxLines() {
            return maxLines;
        }

        public void setMaxLines(int maxLines) {
            this.maxLines = maxLines;
        }

        public String getMinLevel() {
            return minLevel;
        }

        public void setMinLevel(String minLevel) {
            this.minLevel = minLevel;
        }
    }

    /**
     * Security settings for variable redaction.
     */
    public static class Security {

        private List<String> redactVariablePatterns = new ArrayList<>(List.of(
                ".*[Pp]assword",
                ".*[Ss]ecret",
                ".*[Tt]oken"
        ));

        public List<String> getRedactVariablePatterns() {
            return redactVariablePatterns;
        }

        public void setRedactVariablePatterns(List<String> redactVariablePatterns) {
            this.redactVariablePatterns = redactVariablePatterns;
        }
    }
}
