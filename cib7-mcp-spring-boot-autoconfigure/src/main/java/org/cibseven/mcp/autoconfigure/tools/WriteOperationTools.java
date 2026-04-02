package org.cibseven.mcp.autoconfigure.tools;

import org.cibseven.mcp.core.tools.WriteOperationService;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * MCP tool adapter for write operations on the CIB Seven engine.
 * Only active when write operations are explicitly enabled via configuration.
 */
@Component
@ConditionalOnProperty(prefix = "cib7.mcp.write-operations", name = "enabled",
        havingValue = "true", matchIfMissing = false)
public class WriteOperationTools {

    private final WriteOperationService writeOperationService;

    public WriteOperationTools(WriteOperationService writeOperationService) {
        this.writeOperationService = writeOperationService;
    }

    @McpTool(name = "retry_failed_job",
            description = "Retries a failed job by resetting its retry count to 1. " +
                    "Call with confirmed=false first to see what will be affected, then confirmed=true to execute. " +
                    "Requires write operations to be enabled.")
    public String retryFailedJob(
            @McpToolParam(description = "The ID of the failed job to retry") String jobId,
            @McpToolParam(description = "Set to false to preview, true to execute the retry") boolean confirmed) {
        try {
            return writeOperationService.retryFailedJob(jobId, confirmed);
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    @McpTool(name = "restart_process_instance",
            description = "Restarts a completed or terminated process instance. " +
                    "Call with confirmed=false to preview, confirmed=true to execute.")
    public String restartProcessInstance(
            @McpToolParam(description = "The ID of the completed/terminated process instance") String processInstanceId,
            @McpToolParam(description = "Activity ID to restart from (omit to start from the beginning)", required = false) String fromActivityId,
            @McpToolParam(description = "Set to false to preview, true to execute the restart") boolean confirmed) {
        try {
            return writeOperationService.restartProcessInstance(processInstanceId, fromActivityId, confirmed);
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }
}
