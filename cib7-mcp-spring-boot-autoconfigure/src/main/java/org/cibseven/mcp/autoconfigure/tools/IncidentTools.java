package org.cibseven.mcp.autoconfigure.tools;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.cibseven.mcp.autoconfigure.Cib7McpProperties;
import org.cibseven.mcp.core.model.IncidentInfo;
import org.cibseven.mcp.core.tools.IncidentService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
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

    @Tool(name = "list_incidents",
            description = "Lists open engine incidents including failed jobs and failed external tasks. " +
                    "Filter by process definition, instance ID, or incident type " +
                    "(failedJob, failedExternalTask).")
    public String listIncidents(
            @ToolParam(description = "Process definition key to filter by", required = false) String processDefinitionKey,
            @ToolParam(description = "Process instance ID to filter by", required = false) String processInstanceId,
            @ToolParam(description = "Incident type: failedJob, failedExternalTask", required = false) String incidentType) {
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
