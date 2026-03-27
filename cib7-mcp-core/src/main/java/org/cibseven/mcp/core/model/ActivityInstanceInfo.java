package org.cibseven.mcp.core.model;

import java.util.Date;

/**
 * Immutable representation of a historic activity instance within a process.
 */
public record ActivityInstanceInfo(
        String id,
        String activityId,
        String activityName,
        String activityType,
        Date startTime,
        Date endTime,
        Long durationInMillis,
        String taskAssignee
) {
}
