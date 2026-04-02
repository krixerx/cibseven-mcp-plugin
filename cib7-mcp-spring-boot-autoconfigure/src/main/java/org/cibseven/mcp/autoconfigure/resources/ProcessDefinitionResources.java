package org.cibseven.mcp.autoconfigure.resources;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.cibseven.bpm.engine.RepositoryService;
import org.cibseven.bpm.engine.repository.ProcessDefinition;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * MCP resource provider for BPMN process definitions and their XML content.
 */
@Component
public class ProcessDefinitionResources {

    private final RepositoryService repositoryService;
    private final ObjectMapper objectMapper;

    public ProcessDefinitionResources(RepositoryService repositoryService) {
        this.repositoryService = repositoryService;
        this.objectMapper = new ObjectMapper()
                .findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @McpTool(name = "process_definitions",
            description = "List of all deployed BPMN process definitions with key, version, and deployment info")
    public String listProcessDefinitions() {
        try {
            List<ProcessDefinition> definitions = repositoryService.createProcessDefinitionQuery()
                    .latestVersion()
                    .orderByProcessDefinitionKey().asc()
                    .list();

            List<Map<String, Object>> result = definitions.stream()
                    .map(this::toDefinitionMap)
                    .toList();

            return objectMapper.writeValueAsString(result);
        } catch (JsonProcessingException e) {
            return "ERROR: Failed to serialize process definitions: " + e.getMessage();
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    @McpTool(name = "bpmn_xml",
            description = "BPMN XML for a process definition with diagram layout elements stripped for readability")
    public String getBpmnXml(
            @McpToolParam(description = "The process definition ID") String definitionId) {
        try {
            InputStream xmlStream = repositoryService.getProcessModel(definitionId);
            if (xmlStream == null) {
                return "ERROR: No BPMN XML found for definition: " + definitionId;
            }

            String xml;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(xmlStream, StandardCharsets.UTF_8))) {
                xml = reader.lines().collect(Collectors.joining("\n"));
            }

            // Strip bpmndi:BPMNDiagram elements for readability
            xml = xml.replaceAll("(?s)<bpmndi:BPMNDiagram[^>]*>.*?</bpmndi:BPMNDiagram>", "");
            // Clean up any resulting blank lines
            xml = xml.replaceAll("(?m)^\\s*$\\n", "");

            return xml;
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    private Map<String, Object> toDefinitionMap(ProcessDefinition def) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", def.getId());
        map.put("key", def.getKey());
        map.put("name", def.getName());
        map.put("version", def.getVersion());
        map.put("deploymentId", def.getDeploymentId());
        map.put("resourceName", def.getResourceName());
        map.put("description", def.getDescription());
        map.put("suspended", def.isSuspended());
        return map;
    }
}
