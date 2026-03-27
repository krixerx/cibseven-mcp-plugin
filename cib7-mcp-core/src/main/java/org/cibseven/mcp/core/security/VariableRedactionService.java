package org.cibseven.mcp.core.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.cibseven.mcp.core.model.ProcessVariableInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Redacts process variable values and JSON field values whose names match
 * any of the configured patterns. Pattern matching is performed against
 * variable/field names, not their values.
 */
public class VariableRedactionService {

    private static final Logger log = LoggerFactory.getLogger(VariableRedactionService.class);
    private static final String REDACTED = "[REDACTED]";

    private final List<Pattern> compiledPatterns;
    private final ObjectMapper objectMapper;

    /**
     * @param patterns list of regex patterns to match against variable/field names
     */
    public VariableRedactionService(List<String> patterns) {
        this.compiledPatterns = new ArrayList<>();
        if (patterns != null) {
            for (String p : patterns) {
                try {
                    compiledPatterns.add(Pattern.compile(p, Pattern.CASE_INSENSITIVE));
                } catch (Exception e) {
                    log.warn("Invalid redaction pattern '{}': {}", p, e.getMessage());
                }
            }
        }
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Returns a new list with redacted values for any variable whose name
     * matches a configured pattern.
     */
    public List<ProcessVariableInfo> redactVariables(List<ProcessVariableInfo> variables) {
        if (variables == null) {
            return List.of();
        }
        List<ProcessVariableInfo> result = new ArrayList<>(variables.size());
        for (ProcessVariableInfo var : variables) {
            if (shouldRedact(var.name())) {
                result.add(new ProcessVariableInfo(var.name(), var.type(), REDACTED, var.processInstanceId()));
            } else {
                result.add(var);
            }
        }
        return result;
    }

    /**
     * Scans a JSON string for field names matching configured patterns and replaces
     * their values with "[REDACTED]". Returns the modified JSON string.
     * If the input is null, empty, or not valid JSON, returns it unchanged.
     */
    public String redactJsonResponse(String json) {
        if (json == null || json.isBlank() || compiledPatterns.isEmpty()) {
            return json;
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            redactNode(root);
            return objectMapper.writeValueAsString(root);
        } catch (JsonProcessingException e) {
            log.warn("Failed to parse JSON for redaction: {}", e.getMessage());
            return json;
        }
    }

    private void redactNode(JsonNode node) {
        if (node.isObject()) {
            ObjectNode obj = (ObjectNode) node;
            Iterator<Map.Entry<String, JsonNode>> fields = obj.fields();
            List<String> fieldsToRedact = new ArrayList<>();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                if (shouldRedact(entry.getKey())) {
                    fieldsToRedact.add(entry.getKey());
                } else {
                    redactNode(entry.getValue());
                }
            }
            for (String fieldName : fieldsToRedact) {
                obj.put(fieldName, REDACTED);
            }
        } else if (node.isArray()) {
            ArrayNode arr = (ArrayNode) node;
            for (int i = 0; i < arr.size(); i++) {
                redactNode(arr.get(i));
            }
        }
    }

    private boolean shouldRedact(String name) {
        if (name == null) {
            return false;
        }
        for (Pattern pattern : compiledPatterns) {
            if (pattern.matcher(name).matches()) {
                return true;
            }
        }
        return false;
    }
}
