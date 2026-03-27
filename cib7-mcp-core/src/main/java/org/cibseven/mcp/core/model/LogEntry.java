package org.cibseven.mcp.core.model;

/**
 * Immutable representation of a log entry.
 *
 * @param stackTrace nullable; present only when the log entry includes an exception
 */
public record LogEntry(
        String timestamp,
        String level,
        String loggerName,
        String threadName,
        String message,
        String stackTrace
) {
}
