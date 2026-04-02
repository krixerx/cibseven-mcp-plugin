package org.cibseven.mcp.autoconfigure.tools;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.cibseven.mcp.autoconfigure.Cib7McpProperties;
import org.cibseven.mcp.core.model.IncidentInfo;
import org.cibseven.mcp.core.tools.IncidentService;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * MCP tool adapter for incident query operations.
 * Delegates to {@link IncidentService} and serializes results to JSON.
 */
@Component
public class IncidentTools {

    private final IncidentService incidentService;
    private final Cib7McpProperties properties;
    private final ObjectMapper objectMapper;

    public IncidentTools(IncidentService incidentService, Cib7McpProperties properties) {
        this.incidentService = incidentService;
        this.properties = properties;
        this.objectMapper = new ObjectMapper()
                .findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @McpTool(name = "list_incidents",
            description = "Lists open engine incidents including failed jobs and failed external tasks. " +
                    "Filter by process definition, instance ID, or incident type " +
                    "(failedJob, failedExternalTask).")
    public String listIncidents(
            @McpToolParam(description = "Process definition key to filter by", required = false) String processDefinitionKey,
            @McpToolParam(description = "Process instance ID to filter by", required = false) String processInstanceId,
            @McpToolParam(description = "Incident type: failedJob, failedExternalTask", required = false) String incidentType) {
        try {
            List<IncidentInfo> incidents = incidentService.listIncidents(
                    processDefinitionKey, processInstanceId, incidentType,
                    properties.getDb().getMaxResults());
            return objectMapper.writeValueAsString(incidents);
        } catch (JsonProcessingException e) {
            return "ERROR: Failed to serialize result: " + e.getMessage();
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }
}
