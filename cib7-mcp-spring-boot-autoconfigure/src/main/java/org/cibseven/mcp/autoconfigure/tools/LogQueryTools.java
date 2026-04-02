package org.cibseven.mcp.autoconfigure.tools;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.cibseven.mcp.autoconfigure.Cib7McpProperties;
import org.cibseven.mcp.autoconfigure.log.Cib7McpLogAppender;
import org.cibseven.mcp.core.model.LogEntry;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;

import java.util.List;

/**
 * MCP tool adapter for querying application logs from the in-memory ring buffer.
 * Only active when Logback is on the classpath. Registered as a bean by
 * {@link org.cibseven.mcp.autoconfigure.Cib7McpLogbackConfiguration} (not via component scan)
 * to avoid classloading Logback types in Log4j2 environments.
 */
public class LogQueryTools {

    private final Cib7McpLogAppender logAppender;
    private final Cib7McpProperties properties;
    private final ObjectMapper objectMapper;

    public LogQueryTools(Cib7McpLogAppender logAppender, Cib7McpProperties properties) {
        this.logAppender = logAppender;
        this.properties = properties;
        this.objectMapper = new ObjectMapper()
                .findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @McpTool(name = "get_recent_logs",
            description = "Returns recent log events from the application. Filter by level " +
                    "(ERROR, WARN, INFO, DEBUG), text search (grep), time range " +
                    "(since: ISO 8601 or relative like 10m, 1h, 24h), or logger name prefix.")
    public String getRecentLogs(
            @McpToolParam(description = "Minimum log level: DEBUG, INFO, WARN, ERROR", required = false) String level,
            @McpToolParam(description = "Case-insensitive text search on log messages", required = false) String grep,
            @McpToolParam(description = "Time filter: ISO 8601 timestamp or relative duration like 10m, 1h, 24h", required = false) String since,
            @McpToolParam(description = "Logger name prefix to filter by", required = false) String loggerName) {
        try {
            int maxLines = properties.getLogs().getMaxLines();
            List<LogEntry> entries = logAppender.getRecentLogs(level, grep, since, loggerName, maxLines);
            return objectMapper.writeValueAsString(entries);
        } catch (JsonProcessingException e) {
            return "ERROR: Failed to serialize log entries: " + e.getMessage();
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }
}
