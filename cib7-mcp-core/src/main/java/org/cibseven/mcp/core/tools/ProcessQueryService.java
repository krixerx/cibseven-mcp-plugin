package org.cibseven.mcp.core.tools;

import org.cibseven.bpm.engine.HistoryService;
import org.cibseven.bpm.engine.ProcessEngineException;
import org.cibseven.bpm.engine.history.HistoricActivityInstance;
import org.cibseven.bpm.engine.history.HistoricActivityInstanceQuery;
import org.cibseven.bpm.engine.history.HistoricProcessInstance;
import org.cibseven.bpm.engine.history.HistoricProcessInstanceQuery;
import org.cibseven.bpm.engine.history.HistoricVariableInstance;
import org.cibseven.mcp.core.model.ActivityInstanceInfo;
import org.cibseven.mcp.core.model.ProcessInstanceInfo;
import org.cibseven.mcp.core.model.ProcessVariableInfo;
import org.cibseven.mcp.core.security.VariableRedactionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for querying process engine history. Uses the CIB Seven {@link HistoryService}
 * to retrieve process instances, activity instances, and variables.
 */
public class ProcessQueryService {

    private static final Logger log = LoggerFactory.getLogger(ProcessQueryService.class);

    private final HistoryService historyService;
    private final VariableRedactionService redactionService;

    public ProcessQueryService(HistoryService historyService, VariableRedactionService redactionService) {
        this.historyService = historyService;
        this.redactionService = redactionService;
    }

    /**
     * Lists historic process instances, optionally filtered by definition key, status, and business key.
     *
     * @param processDefinitionKey filter by process definition key (nullable)
     * @param status               filter by status: ACTIVE, COMPLETED, SUSPENDED, or EXTERNALLY_TERMINATED (nullable)
     * @param businessKey           filter by business key (nullable)
     * @param limit                maximum number of results
     * @return list of process instance info objects
     */
    public List<ProcessInstanceInfo> listProcessInstances(String processDefinitionKey, String status,
                                                          String businessKey, int limit) {
        try {
            HistoricProcessInstanceQuery query = historyService.createHistoricProcessInstanceQuery();

            if (processDefinitionKey != null && !processDefinitionKey.isBlank()) {
                query.processDefinitionKey(processDefinitionKey);
            }
            if (businessKey != null && !businessKey.isBlank()) {
                query.processInstanceBusinessKey(businessKey);
            }
            applyStatusFilter(query, status);

            query.orderByProcessInstanceStartTime().desc();
            List<HistoricProcessInstance> instances = query.listPage(0, limit);

            return instances.stream().map(this::toProcessInstanceInfo).toList();
        } catch (ProcessEngineException e) {
            log.error("Failed to list process instances: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to list process instances: " + e.getMessage(), e);
        }
    }

    /**
     * Retrieves a single historic process instance by its ID.
     *
     * @param processInstanceId the process instance ID
     * @return the process instance info
     * @throws IllegalArgumentException if not found
     */
    public ProcessInstanceInfo getProcessInstance(String processInstanceId) {
        try {
            HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();

            if (instance == null) {
                throw new IllegalArgumentException("Process instance not found: " + processInstanceId);
            }
            return toProcessInstanceInfo(instance);
        } catch (ProcessEngineException e) {
            log.error("Failed to get process instance {}: {}", processInstanceId, e.getMessage(), e);
            throw new RuntimeException("Failed to get process instance: " + e.getMessage(), e);
        }
    }

    /**
     * Lists historic activity instances for a given process instance, ordered by start time ascending.
     *
     * @param processInstanceId the process instance ID
     * @param limit             maximum number of results
     * @return list of activity instance info objects
     */
    public List<ActivityInstanceInfo> listActivityInstances(String processInstanceId, int limit) {
        try {
            HistoricActivityInstanceQuery query = historyService.createHistoricActivityInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .orderByHistoricActivityInstanceStartTime().asc();

            List<HistoricActivityInstance> activities = query.listPage(0, limit);

            return activities.stream().map(this::toActivityInstanceInfo).toList();
        } catch (ProcessEngineException e) {
            log.error("Failed to list activity instances for {}: {}", processInstanceId, e.getMessage(), e);
            throw new RuntimeException("Failed to list activity instances: " + e.getMessage(), e);
        }
    }

    /**
     * Retrieves all process variables for a given process instance, with redaction applied.
     *
     * @param processInstanceId the process instance ID
     * @return list of process variable info objects (redacted where applicable)
     */
    public List<ProcessVariableInfo> getProcessVariables(String processInstanceId) {
        try {
            List<HistoricVariableInstance> variables = historyService.createHistoricVariableInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .list();

            List<ProcessVariableInfo> varInfos = variables.stream()
                    .map(v -> new ProcessVariableInfo(
                            v.getName(),
                            v.getTypeName(),
                            v.getValue(),
                            v.getProcessInstanceId()
                    ))
                    .toList();

            return redactionService.redactVariables(varInfos);
        } catch (ProcessEngineException e) {
            log.error("Failed to get variables for {}: {}", processInstanceId, e.getMessage(), e);
            throw new RuntimeException("Failed to get process variables: " + e.getMessage(), e);
        }
    }

    /**
     * Queries historic process instances with date-range and business key filters.
     *
     * @param processDefinitionKey filter by definition key (nullable)
     * @param startedAfter         ISO 8601 date/time string for minimum start time (nullable)
     * @param startedBefore        ISO 8601 date/time string for maximum start time (nullable)
     * @param businessKey          filter by business key (nullable)
     * @param limit                maximum number of results
     * @return list of process instance info objects
     */
    public List<ProcessInstanceInfo> queryHistory(String processDefinitionKey, String startedAfter,
                                                   String startedBefore, String businessKey, int limit) {
        try {
            HistoricProcessInstanceQuery query = historyService.createHistoricProcessInstanceQuery();

            if (processDefinitionKey != null && !processDefinitionKey.isBlank()) {
                query.processDefinitionKey(processDefinitionKey);
            }
            if (businessKey != null && !businessKey.isBlank()) {
                query.processInstanceBusinessKey(businessKey);
            }
            if (startedAfter != null && !startedAfter.isBlank()) {
                query.startedAfter(parseIsoDate(startedAfter));
            }
            if (startedBefore != null && !startedBefore.isBlank()) {
                query.startedBefore(parseIsoDate(startedBefore));
            }

            query.orderByProcessInstanceStartTime().desc();
            List<HistoricProcessInstance> instances = query.listPage(0, limit);

            return instances.stream().map(this::toProcessInstanceInfo).toList();
        } catch (ProcessEngineException e) {
            log.error("Failed to query history: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to query process history: " + e.getMessage(), e);
        }
    }

    /**
     * Counts process instances grouped by state for a given process definition key.
     *
     * @param processDefinitionKey the process definition key (nullable for all definitions)
     * @return map with keys ACTIVE, COMPLETED, SUSPENDED and their respective counts
     */
    public Map<String, Long> countProcessInstances(String processDefinitionKey) {
        try {
            Map<String, Long> counts = new LinkedHashMap<>();

            counts.put("ACTIVE", countByState(processDefinitionKey, "ACTIVE"));
            counts.put("COMPLETED", countByState(processDefinitionKey, "COMPLETED"));
            counts.put("SUSPENDED", countByState(processDefinitionKey, "SUSPENDED"));

            return counts;
        } catch (ProcessEngineException e) {
            log.error("Failed to count process instances: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to count process instances: " + e.getMessage(), e);
        }
    }

    private long countByState(String processDefinitionKey, String state) {
        HistoricProcessInstanceQuery query = historyService.createHistoricProcessInstanceQuery();
        if (processDefinitionKey != null && !processDefinitionKey.isBlank()) {
            query.processDefinitionKey(processDefinitionKey);
        }
        applyStatusFilter(query, state);
        return query.count();
    }

    private void applyStatusFilter(HistoricProcessInstanceQuery query, String status) {
        if (status == null || status.isBlank()) {
            return;
        }
        switch (status.toUpperCase()) {
            case "ACTIVE" -> query.active();
            case "COMPLETED" -> query.completed();
            case "SUSPENDED" -> query.suspended();
            case "EXTERNALLY_TERMINATED" -> query.externallyTerminated();
            default -> log.warn("Unknown process instance status filter: {}", status);
        }
    }

    private ProcessInstanceInfo toProcessInstanceInfo(HistoricProcessInstance instance) {
        String state;
        if (instance.getEndTime() == null) {
            state = instance.getState() != null ? instance.getState() : "ACTIVE";
        } else {
            state = instance.getState() != null ? instance.getState() : "COMPLETED";
        }
        return new ProcessInstanceInfo(
                instance.getId(),
                instance.getProcessDefinitionId(),
                instance.getProcessDefinitionKey(),
                instance.getBusinessKey(),
                instance.getStartTime(),
                instance.getEndTime(),
                state,
                instance.getDurationInMillis()
        );
    }

    private ActivityInstanceInfo toActivityInstanceInfo(HistoricActivityInstance activity) {
        return new ActivityInstanceInfo(
                activity.getId(),
                activity.getActivityId(),
                activity.getActivityName(),
                activity.getActivityType(),
                activity.getStartTime(),
                activity.getEndTime(),
                activity.getDurationInMillis(),
                activity.getAssignee()
        );
    }

    private Date parseIsoDate(String isoDate) {
        try {
            // Try parsing as OffsetDateTime first (e.g. "2024-01-15T10:30:00+01:00")
            OffsetDateTime odt = OffsetDateTime.parse(isoDate);
            return Date.from(odt.toInstant());
        } catch (DateTimeParseException e1) {
            try {
                // Fall back to Instant (e.g. "2024-01-15T10:30:00Z")
                Instant instant = Instant.parse(isoDate);
                return Date.from(instant);
            } catch (DateTimeParseException e2) {
                throw new IllegalArgumentException("Invalid ISO 8601 date: " + isoDate);
            }
        }
    }
}
