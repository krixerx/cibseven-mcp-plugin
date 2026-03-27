package org.cibseven.mcp.core.tools;

import org.cibseven.bpm.engine.HistoryService;
import org.cibseven.bpm.engine.ManagementService;
import org.cibseven.bpm.engine.ProcessEngineException;
import org.cibseven.bpm.engine.RuntimeService;
import org.cibseven.bpm.engine.history.HistoricProcessInstance;
import org.cibseven.bpm.engine.management.JobDefinition;
import org.cibseven.bpm.engine.runtime.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Service for write operations against the process engine, including job retries
 * and process instance restarts. All mutating operations require explicit confirmation
 * to prevent accidental changes.
 */
public class WriteOperationService {

    private static final Logger log = LoggerFactory.getLogger(WriteOperationService.class);

    private final ManagementService managementService;
    private final RuntimeService runtimeService;
    private final HistoryService historyService;

    public WriteOperationService(ManagementService managementService, RuntimeService runtimeService,
                                 HistoryService historyService) {
        this.managementService = managementService;
        this.runtimeService = runtimeService;
        this.historyService = historyService;
    }

    /**
     * Retries a failed job. When not confirmed, returns a preview of the operation.
     * When confirmed, sets the job retries to 1 so the engine re-executes the job.
     *
     * @param jobId     the ID of the failed job
     * @param confirmed whether the operation has been confirmed by the user
     * @return a description of the action taken or to be taken
     */
    public String retryFailedJob(String jobId, boolean confirmed) {
        try {
            Job job = managementService.createJobQuery()
                    .jobId(jobId)
                    .singleResult();

            if (job == null) {
                throw new IllegalArgumentException("Job not found: " + jobId);
            }

            if (!confirmed) {
                StringBuilder preview = new StringBuilder();
                preview.append("Preview: Retry failed job\n");
                preview.append("  Job ID: ").append(job.getId()).append("\n");
                preview.append("  Process Instance ID: ").append(job.getProcessInstanceId()).append("\n");
                preview.append("  Process Definition ID: ").append(job.getProcessDefinitionId()).append("\n");
                preview.append("  Exception Message: ").append(job.getExceptionMessage()).append("\n");
                preview.append("  Current Retries: ").append(job.getRetries()).append("\n");
                preview.append("  Action: Set retries to 1 so the engine re-executes this job.\n");
                preview.append("Confirm to proceed.");
                return preview.toString();
            }

            managementService.setJobRetries(jobId, 1);
            log.info("Successfully set retries to 1 for job {}", jobId);
            return "Successfully retried job " + jobId + ". Retries set to 1.";
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (ProcessEngineException e) {
            log.error("Failed to retry job {}: {}", jobId, e.getMessage(), e);
            throw new RuntimeException("Failed to retry job: " + e.getMessage(), e);
        }
    }

    /**
     * Restarts a completed/terminated process instance from a specific activity.
     * When not confirmed, returns a preview. When confirmed, executes the restart.
     *
     * @param processInstanceId the ID of the historic process instance to restart
     * @param fromActivityId    the activity ID to start from (nullable; defaults to the start event)
     * @param confirmed         whether the operation has been confirmed by the user
     * @return a description of the action taken or to be taken
     */
    public String restartProcessInstance(String processInstanceId, String fromActivityId, boolean confirmed) {
        try {
            HistoricProcessInstance historicInstance = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .singleResult();

            if (historicInstance == null) {
                throw new IllegalArgumentException("Historic process instance not found: " + processInstanceId);
            }

            String processDefinitionId = historicInstance.getProcessDefinitionId();
            String activityToStart = (fromActivityId != null && !fromActivityId.isBlank())
                    ? fromActivityId
                    : findStartEventId(processDefinitionId);

            if (!confirmed) {
                StringBuilder preview = new StringBuilder();
                preview.append("Preview: Restart process instance\n");
                preview.append("  Process Instance ID: ").append(processInstanceId).append("\n");
                preview.append("  Process Definition ID: ").append(processDefinitionId).append("\n");
                preview.append("  Process Definition Key: ").append(historicInstance.getProcessDefinitionKey()).append("\n");
                preview.append("  Business Key: ").append(historicInstance.getBusinessKey()).append("\n");
                preview.append("  Original State: ").append(historicInstance.getState()).append("\n");
                preview.append("  Start from Activity: ").append(activityToStart).append("\n");
                preview.append("  Action: Create a new process instance starting at the specified activity.\n");
                preview.append("Confirm to proceed.");
                return preview.toString();
            }

            runtimeService.restartProcessInstances(processDefinitionId)
                    .processInstanceIds(processInstanceId)
                    .startBeforeActivity(activityToStart)
                    .execute();

            log.info("Successfully restarted process instance {} from activity {}",
                    processInstanceId, activityToStart);
            return "Successfully restarted process instance " + processInstanceId
                    + " from activity '" + activityToStart + "'.";
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (ProcessEngineException e) {
            log.error("Failed to restart process instance {}: {}", processInstanceId, e.getMessage(), e);
            throw new RuntimeException("Failed to restart process instance: " + e.getMessage(), e);
        }
    }

    /**
     * Attempts to find the start event activity ID for a process definition by looking
     * at the historic activity instances. Falls back to a conventional ID if none is found.
     */
    private String findStartEventId(String processDefinitionId) {
        try {
            var startEvents = historyService.createHistoricActivityInstanceQuery()
                    .processDefinitionId(processDefinitionId)
                    .activityType("startEvent")
                    .orderByHistoricActivityInstanceStartTime().asc()
                    .listPage(0, 1);

            if (!startEvents.isEmpty()) {
                return startEvents.get(0).getActivityId();
            }
        } catch (ProcessEngineException e) {
            log.warn("Could not look up start event for {}: {}", processDefinitionId, e.getMessage());
        }
        // Conventional fallback
        return "startEvent";
    }
}
