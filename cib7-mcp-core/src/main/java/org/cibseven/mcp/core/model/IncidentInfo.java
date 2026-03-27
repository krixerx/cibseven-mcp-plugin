package org.cibseven.mcp.core.model;

import java.util.Date;

/**
 * Immutable representation of a runtime incident in the process engine.
 */
public record IncidentInfo(
        String id,
        String incidentType,
        String incidentMessage,
        String activityId,
        String processInstanceId,
        String processDefinitionKey,
        Date createTime,
        String jobId
) {
}
