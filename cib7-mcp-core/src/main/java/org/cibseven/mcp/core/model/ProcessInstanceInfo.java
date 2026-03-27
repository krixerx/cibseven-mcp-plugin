package org.cibseven.mcp.core.model;

import java.util.Date;

/**
 * Immutable representation of a process instance, suitable for both active and historic instances.
 */
public record ProcessInstanceInfo(
        String id,
        String processDefinitionId,
        String processDefinitionKey,
        String businessKey,
        Date startTime,
        Date endTime,
        String state,
        Long durationInMillis
) {
}
