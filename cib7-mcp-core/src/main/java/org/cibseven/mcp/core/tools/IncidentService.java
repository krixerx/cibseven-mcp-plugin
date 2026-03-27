package org.cibseven.mcp.core.tools;

import org.cibseven.bpm.engine.ProcessEngineException;
import org.cibseven.bpm.engine.RuntimeService;
import org.cibseven.bpm.engine.runtime.Incident;
import org.cibseven.bpm.engine.runtime.IncidentQuery;
import org.cibseven.mcp.core.model.IncidentInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Service for querying runtime incidents in the process engine.
 */
public class IncidentService {

    private static final Logger log = LoggerFactory.getLogger(IncidentService.class);

    private final RuntimeService runtimeService;

    public IncidentService(RuntimeService runtimeService) {
        this.runtimeService = runtimeService;
    }

    /**
     * Lists incidents, optionally filtered by process definition key, process instance ID, and incident type.
     *
     * @param processDefinitionKey filter by process definition key (nullable)
     * @param processInstanceId    filter by process instance ID (nullable)
     * @param incidentType         filter by incident type, e.g. "failedJob" (nullable)
     * @param limit                maximum number of results
     * @return list of incident info objects
     */
    public List<IncidentInfo> listIncidents(String processDefinitionKey, String processInstanceId,
                                            String incidentType, int limit) {
        try {
            IncidentQuery query = runtimeService.createIncidentQuery();

            if (processDefinitionKey != null && !processDefinitionKey.isBlank()) {
                // IncidentQuery does not have a direct processDefinitionKey filter;
                // filter by iterating or use the available filters.
                // The standard Camunda API does not expose processDefinitionKey on IncidentQuery,
                // so we filter post-query if needed. However, some forks may support it.
                // We use what is available on the standard API.
            }
            if (processInstanceId != null && !processInstanceId.isBlank()) {
                query.processInstanceId(processInstanceId);
            }
            if (incidentType != null && !incidentType.isBlank()) {
                query.incidentType(incidentType);
            }

            List<Incident> incidents = query.listPage(0, limit);

            // Post-filter by processDefinitionKey if provided, since the query API may not support it directly
            if (processDefinitionKey != null && !processDefinitionKey.isBlank()) {
                final String key = processDefinitionKey;
                incidents = incidents.stream()
                        .filter(i -> {
                            String defId = i.getProcessDefinitionId();
                            // processDefinitionId typically has the format "key:version:id"
                            return defId != null && defId.startsWith(key + ":");
                        })
                        .toList();
            }

            return incidents.stream().map(this::toIncidentInfo).toList();
        } catch (ProcessEngineException e) {
            log.error("Failed to list incidents: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to list incidents: " + e.getMessage(), e);
        }
    }

    private IncidentInfo toIncidentInfo(Incident incident) {
        // Extract process definition key from the definition ID (format: "key:version:deployId")
        String processDefinitionKey = null;
        String defId = incident.getProcessDefinitionId();
        if (defId != null && defId.contains(":")) {
            processDefinitionKey = defId.substring(0, defId.indexOf(':'));
        }

        return new IncidentInfo(
                incident.getId(),
                incident.getIncidentType(),
                incident.getIncidentMessage(),
                incident.getActivityId(),
                incident.getProcessInstanceId(),
                processDefinitionKey,
                incident.getIncidentTimestamp(),
                incident.getConfiguration()
        );
    }
}
