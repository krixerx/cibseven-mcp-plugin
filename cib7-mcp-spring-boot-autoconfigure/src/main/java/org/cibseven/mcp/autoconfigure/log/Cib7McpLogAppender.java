package org.cibseven.mcp.autoconfigure.log;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.AppenderBase;
import org.cibseven.mcp.core.model.LogEntry;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Logback appender that maintains a thread-safe ring buffer of recent log entries.
 * Supports filtering by level, grep text, time range, and logger name prefix.
 */
public class Cib7McpLogAppender extends AppenderBase<ILoggingEvent> {

    private static final Pattern RELATIVE_TIME_PATTERN = Pattern.compile("^(\\d+)([smhd])$");
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ISO_INSTANT;

    private final Deque<LogEntry> buffer = new ConcurrentLinkedDeque<>();
    private final AtomicInteger size = new AtomicInteger(0);

    private int bufferSize = 2000;

    public int getBufferSize() {
        return bufferSize;
    }

    public void setBufferSize(int bufferSize) {
        this.bufferSize = bufferSize;
    }

    @Override
    protected void append(ILoggingEvent event) {
        String stackTrace = null;
        IThrowableProxy throwableProxy = event.getThrowableProxy();
        if (throwableProxy != null) {
            stackTrace = ThrowableProxyUtil.asString(throwableProxy);
        }

        LogEntry entry = new LogEntry(
                Instant.ofEpochMilli(event.getTimeStamp()).toString(),
                event.getLevel().toString(),
                event.getLoggerName(),
                event.getThreadName(),
                event.getFormattedMessage(),
                stackTrace
        );

        buffer.addLast(entry);
        int currentSize = size.incrementAndGet();

        // Evict oldest entries if over capacity
        while (currentSize > bufferSize) {
            LogEntry removed = buffer.pollFirst();
            if (removed != null) {
                currentSize = size.decrementAndGet();
            } else {
                break;
            }
        }
    }

    /**
     * Returns recent log entries matching the given filters.
     *
     * @param level      minimum log level (DEBUG, INFO, WARN, ERROR); nullable for all levels
     * @param grep       case-insensitive substring match on the log message; nullable
     * @param since      time filter: ISO 8601 timestamp or relative like "10m", "1h", "24h"; nullable
     * @param loggerName logger name prefix filter; nullable
     * @param maxLines   maximum number of entries to return
     * @return filtered list of log entries, most recent last
     */
    public List<LogEntry> getRecentLogs(String level, String grep, String since,
                                        String loggerName, int maxLines) {
        Level minLevel = parseLevel(level);
        Instant sinceInstant = parseSince(since);
        String grepLower = (grep != null && !grep.isBlank()) ? grep.toLowerCase(Locale.ROOT) : null;

        List<LogEntry> result = new ArrayList<>();

        for (LogEntry entry : buffer) {
            if (minLevel != null && !meetsMinLevel(entry.level(), minLevel)) {
                continue;
            }
            if (grepLower != null && !entry.message().toLowerCase(Locale.ROOT).contains(grepLower)) {
                continue;
            }
            if (sinceInstant != null) {
                try {
                    Instant entryTime = Instant.parse(entry.timestamp());
                    if (entryTime.isBefore(sinceInstant)) {
                        continue;
                    }
                } catch (DateTimeParseException e) {
                    // Skip entries with unparsable timestamps
                    continue;
                }
            }
            if (loggerName != null && !loggerName.isBlank()
                    && !entry.loggerName().startsWith(loggerName)) {
                continue;
            }

            result.add(entry);
        }

        // Return only the last maxLines entries
        if (result.size() > maxLines) {
            return result.subList(result.size() - maxLines, result.size());
        }
        return result;
    }

    private Level parseLevel(String level) {
        if (level == null || level.isBlank()) {
            return null;
        }
        try {
            return Level.valueOf(level.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private boolean meetsMinLevel(String entryLevel, Level minLevel) {
        try {
            Level actual = Level.valueOf(entryLevel);
            return actual.isGreaterOrEqual(minLevel);
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    private Instant parseSince(String since) {
        if (since == null || since.isBlank()) {
            return null;
        }

        // Try relative time pattern first (e.g., "10m", "1h", "24h", "7d")
        Matcher matcher = RELATIVE_TIME_PATTERN.matcher(since.trim());
        if (matcher.matches()) {
            long amount = Long.parseLong(matcher.group(1));
            String unit = matcher.group(2);
            Duration duration = switch (unit) {
                case "s" -> Duration.ofSeconds(amount);
                case "m" -> Duration.ofMinutes(amount);
                case "h" -> Duration.ofHours(amount);
                case "d" -> Duration.ofDays(amount);
                default -> Duration.ZERO;
            };
            return Instant.now().minus(duration);
        }

        // Try ISO 8601 parsing
        try {
            return Instant.parse(since);
        } catch (DateTimeParseException e) {
            // Ignore and return null
        }

        try {
            return java.time.OffsetDateTime.parse(since).toInstant();
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
