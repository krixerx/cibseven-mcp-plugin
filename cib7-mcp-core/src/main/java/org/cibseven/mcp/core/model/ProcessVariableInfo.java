package org.cibseven.mcp.core.model;

/**
 * Immutable representation of a process variable.
 */
public record ProcessVariableInfo(
        String name,
        String type,
        Object value,
        String processInstanceId
) {
}
