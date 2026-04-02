package org.cibseven.mcp.autoconfigure.prompts;

import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * MCP prompt templates for common diagnostic workflows.
 */
@Component
public class DiagnosticPrompts {

    @McpTool(name = "diagnose_stuck_process",
            description = "Step-by-step diagnostic for a process instance that appears stuck or stalled")
    public String diagnoseStuckProcess(
            @McpToolParam(description = "The process instance ID to diagnose") String processInstanceId) {
        return """
                Diagnose the stuck/stalled process instance: %s

                Follow these steps in order, calling each tool and analyzing the results before proceeding:

                1. **Get process instance details**
                   Call `get_process_instance` with processInstanceId="%s"
                   - Check the current state (ACTIVE, SUSPENDED, etc.)
                   - Note the process definition key and when it started
                   - If the instance is COMPLETED or TERMINATED, report that it is not stuck

                2. **Trace the execution path**
                   Call `list_activity_instances` with processInstanceId="%s"
                   - Identify the last completed activity and its timestamp
                   - Look for activities that started but never ended (these are where the process is waiting)
                   - Check for unusually long durations between activities

                3. **Check for incidents**
                   Call `list_incidents` with processInstanceId="%s"
                   - Look for failedJob or failedExternalTask incidents
                   - Note any error messages that explain why the process is stuck

                4. **Inspect process variables**
                   Call `get_process_variables` with processInstanceId="%s"
                   - Look for variables that might indicate why the process is waiting
                   - Check for error flags, retry counters, or status fields
                   - Note: variable values may be redacted for security

                5. **Check recent logs**
                   Call `get_recent_logs` with grep="%s" or with the process definition key
                   - Look for ERROR or WARN log entries related to this process
                   - Check for exception stack traces that explain failures

                6. **Synthesize findings**
                   Based on all gathered information, provide:
                   - A clear diagnosis of why the process is stuck
                   - The specific activity or step where it is blocked
                   - The root cause (failed job, waiting for external input, missing data, etc.)
                   - Recommended actions to resolve the issue
                   - If write operations are enabled, suggest specific remediation steps
                """.formatted(processInstanceId, processInstanceId, processInstanceId,
                processInstanceId, processInstanceId, processInstanceId);
    }

    @McpTool(name = "incident_report",
            description = "Generate a summary report of all open incidents with affected processes and recommended actions")
    public String incidentReport() {
        return """
                Generate a comprehensive incident report for all open incidents in the process engine.

                Follow these steps:

                1. **List all open incidents**
                   Call `list_incidents` with no filters to get all open incidents.
                   - Group incidents by type (failedJob, failedExternalTask, etc.)
                   - Group incidents by process definition key
                   - Note the total count and when the oldest incident was created

                2. **For each unique process definition affected:**
                   Call `get_process_instance` for a representative process instance ID from the incidents.
                   - Determine the process definition name and version
                   - Check if the process is actively used or a legacy definition

                3. **For each incident (or a representative sample if there are many):**
                   Call `get_process_variables` for the affected process instance.
                   - Look for variables that explain the failure context
                   - Identify common patterns across incidents (same error, same variable values)

                4. **Compile the report with these sections:**

                   ## Incident Summary
                   - Total open incidents
                   - Breakdown by type and process definition
                   - Time range (oldest to newest incident)

                   ## Affected Processes
                   For each process definition:
                   - Number of affected instances
                   - Common error messages
                   - Typical failure point (activity ID/name)

                   ## Root Cause Analysis
                   - Group incidents by likely root cause
                   - Identify systemic issues vs. one-off failures

                   ## Recommended Actions
                   For each group of incidents:
                   - Specific remediation steps
                   - Whether a job retry would help
                   - Whether code/configuration changes are needed
                   - Priority (Critical / High / Medium / Low)
                """;
    }
}
