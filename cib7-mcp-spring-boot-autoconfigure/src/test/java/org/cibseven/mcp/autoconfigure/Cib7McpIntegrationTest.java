package org.cibseven.mcp.autoconfigure;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.cibseven.bpm.engine.RepositoryService;
import org.cibseven.bpm.engine.RuntimeService;
import org.cibseven.mcp.autoconfigure.log.Cib7McpLogAppender;
import org.cibseven.mcp.autoconfigure.tools.IncidentTools;
import org.cibseven.mcp.autoconfigure.tools.LogQueryTools;
import org.cibseven.mcp.autoconfigure.tools.ProcessQueryTools;
import org.cibseven.mcp.autoconfigure.tools.WriteOperationTools;
import org.cibseven.mcp.core.security.VariableRedactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        classes = TestApplication.class,
        properties = {
                "camunda.bpm.generate-unique-process-engine-name=true",
                "camunda.bpm.generate-unique-process-application-name=true",
                "spring.datasource.generate-unique-name=true",
                "camunda.bpm.job-execution.enabled=false",
                "cib7.mcp.enabled=true",
                "cib7.mcp.write-operations.enabled=true",
                "cib7.mcp.logs.buffer-size=100",
                "spring.ai.mcp.server.enabled=false"
        }
)
@ActiveProfiles("test")
class Cib7McpIntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(Cib7McpIntegrationTest.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired private RuntimeService runtimeService;
    @Autowired private RepositoryService repositoryService;
    @Autowired private ProcessQueryTools processQueryTools;
    @Autowired private IncidentTools incidentTools;
    @Autowired private WriteOperationTools writeOperationTools;
    @Autowired private LogQueryTools logQueryTools;
    @Autowired private VariableRedactionService redactionService;
    @Autowired private Cib7McpLogAppender logAppender;

    private String processInstanceId;

    @BeforeEach
    void setUp() {
        long count = repositoryService.createProcessDefinitionQuery()
                .processDefinitionKey("test-process").count();
        if (count == 0) {
            repositoryService.createDeployment()
                    .addClasspathResource("test-process.bpmn")
                    .deploy();
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("invoiceNumber", "INV-2026-001");
        variables.put("amount", 1500.00);
        variables.put("password", "secret123");
        variables.put("apiSecret", "sk-abc123");

        var instance = runtimeService.startProcessInstanceByKey("test-process", "BK-001", variables);
        processInstanceId = instance.getId();
    }

    // ========== ProcessQueryTools ==========

    @Test
    void listProcessInstances_happyPath() throws Exception {
        String result = processQueryTools.listProcessInstances("test-process", null, null);
        assertNotNull(result);
        assertFalse(result.startsWith("ERROR:"));
        List<Map<String, Object>> instances = parseList(result);
        assertFalse(instances.isEmpty());
        assertEquals("test-process", instances.get(0).get("processDefinitionKey"));
    }

    @Test
    void listProcessInstances_filterByBusinessKey() throws Exception {
        String result = processQueryTools.listProcessInstances(null, null, "BK-001");
        assertFalse(result.startsWith("ERROR:"));
        List<Map<String, Object>> instances = parseList(result);
        assertFalse(instances.isEmpty());
        assertEquals("BK-001", instances.get(0).get("businessKey"));
    }

    @Test
    void listProcessInstances_emptyResult() throws Exception {
        String result = processQueryTools.listProcessInstances("nonexistent-process", null, null);
        assertFalse(result.startsWith("ERROR:"));
        List<Map<String, Object>> instances = parseList(result);
        assertTrue(instances.isEmpty());
    }

    @Test
    void getProcessInstance_happyPath() throws Exception {
        String result = processQueryTools.getProcessInstance(processInstanceId);
        assertFalse(result.startsWith("ERROR:"));
        Map<String, Object> instance = parseMap(result);
        assertEquals(processInstanceId, instance.get("id"));
        assertEquals("test-process", instance.get("processDefinitionKey"));
    }

    @Test
    void getProcessInstance_notFound() {
        String result = processQueryTools.getProcessInstance("nonexistent-id");
        assertTrue(result.startsWith("ERROR:"));
    }

    @Test
    void listActivityInstances_happyPath() throws Exception {
        String result = processQueryTools.listActivityInstances(processInstanceId);
        assertFalse(result.startsWith("ERROR:"));
        List<Map<String, Object>> activities = parseList(result);
        assertFalse(activities.isEmpty());
        assertTrue(activities.stream().anyMatch(a -> "startEvent".equals(a.get("activityType"))));
    }

    @Test
    void getProcessVariables_withRedaction() throws Exception {
        String result = processQueryTools.getProcessVariables(processInstanceId);
        assertFalse(result.startsWith("ERROR:"));
        List<Map<String, Object>> vars = parseList(result);
        assertFalse(vars.isEmpty());

        // invoiceNumber should NOT be redacted
        var invoiceVar = findVar(vars, "invoiceNumber");
        assertTrue(invoiceVar.isPresent());
        assertEquals("INV-2026-001", invoiceVar.get().get("value"));

        // password SHOULD be redacted
        var passwordVar = findVar(vars, "password");
        assertTrue(passwordVar.isPresent());
        assertEquals("[REDACTED]", passwordVar.get().get("value"));

        // apiSecret SHOULD be redacted
        var secretVar = findVar(vars, "apiSecret");
        assertTrue(secretVar.isPresent());
        assertEquals("[REDACTED]", secretVar.get().get("value"));
    }

    @Test
    void queryHistory_happyPath() throws Exception {
        String result = processQueryTools.queryHistory("test-process", null, null, null);
        assertFalse(result.startsWith("ERROR:"));
        List<Map<String, Object>> instances = parseList(result);
        assertFalse(instances.isEmpty());
    }

    @Test
    void queryHistory_invalidDateFormat() {
        String result = processQueryTools.queryHistory(null, "not-a-date", null, null);
        assertTrue(result.startsWith("ERROR:"));
    }

    @Test
    void countProcessInstances_happyPath() throws Exception {
        String result = processQueryTools.countProcessInstances("test-process");
        assertFalse(result.startsWith("ERROR:"));
        Map<String, Object> counts = parseMap(result);
        assertNotNull(counts.get("ACTIVE"));
        assertTrue(((Number) counts.get("ACTIVE")).longValue() > 0);
    }

    // ========== IncidentTools ==========

    @Test
    void listIncidents_emptyResult() throws Exception {
        String result = incidentTools.listIncidents("test-process", null, null);
        assertFalse(result.startsWith("ERROR:"));
        List<Map<String, Object>> incidents = parseList(result);
        assertTrue(incidents.isEmpty());
    }

    // ========== WriteOperationTools ==========

    @Test
    void retryFailedJob_notFound() {
        String result = writeOperationTools.retryFailedJob("nonexistent-job", false);
        assertTrue(result.startsWith("ERROR:"));
    }

    // ========== LogQueryTools ==========

    @Test
    void getRecentLogs_happyPath() {
        log.info("Test log entry for MCP integration test");
        String result = logQueryTools.getRecentLogs("INFO", null, null, null);
        assertNotNull(result);
    }

    @Test
    void getRecentLogs_filterByGrep() {
        log.info("UNIQUE_MARKER_12345 test entry");
        String result = logQueryTools.getRecentLogs(null, "UNIQUE_MARKER_12345", null, null);
        assertNotNull(result);
    }

    // ========== VariableRedactionService ==========

    @Test
    void redactionService_matchesDefaultPatterns() {
        var vars = List.of(
                new org.cibseven.mcp.core.model.ProcessVariableInfo("password", "String", "secret123", "pi1"),
                new org.cibseven.mcp.core.model.ProcessVariableInfo("apiSecret", "String", "sk-abc", "pi1"),
                new org.cibseven.mcp.core.model.ProcessVariableInfo("accessToken", "String", "tok-123", "pi1"),
                new org.cibseven.mcp.core.model.ProcessVariableInfo("invoiceNumber", "String", "INV-001", "pi1")
        );

        var redacted = redactionService.redactVariables(vars);
        assertEquals("[REDACTED]", redacted.get(0).value());
        assertEquals("[REDACTED]", redacted.get(1).value());
        assertEquals("[REDACTED]", redacted.get(2).value());
        assertEquals("INV-001", redacted.get(3).value());
    }

    // ========== Auto-configuration ==========

    @Test
    void autoConfiguration_allBeansRegistered() {
        assertNotNull(processQueryTools);
        assertNotNull(incidentTools);
        assertNotNull(writeOperationTools);
        assertNotNull(logQueryTools);
        assertNotNull(redactionService);
        assertNotNull(logAppender);
    }

    @Test
    void processDefinitionDeployed() {
        long count = repositoryService.createProcessDefinitionQuery()
                .processDefinitionKey("test-process").count();
        assertTrue(count > 0);
    }

    // ========== Helpers ==========

    private List<Map<String, Object>> parseList(String json) throws Exception {
        return objectMapper.readValue(json, new TypeReference<>() {});
    }

    private Map<String, Object> parseMap(String json) throws Exception {
        return objectMapper.readValue(json, new TypeReference<>() {});
    }

    private java.util.Optional<Map<String, Object>> findVar(List<Map<String, Object>> vars, String name) {
        return vars.stream().filter(v -> name.equals(v.get("name"))).findFirst();
    }
}
