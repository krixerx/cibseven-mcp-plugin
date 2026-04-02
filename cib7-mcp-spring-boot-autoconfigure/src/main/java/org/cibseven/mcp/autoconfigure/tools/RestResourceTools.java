package org.cibseven.mcp.autoconfigure.tools;

import org.cibseven.mcp.autoconfigure.Cib7McpProperties;
import org.cibseven.mcp.core.model.RestResourceConfig;
import org.cibseven.mcp.core.security.VariableRedactionService;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * MCP tool adapter for querying configured REST resources.
 * Only endpoints declared in the application configuration are reachable.
 */
@Component
public class RestResourceTools {

    private final Cib7McpProperties properties;
    private final RestTemplate restTemplate;
    private final VariableRedactionService redactionService;

    @Value("${server.port:8080}")
    private int serverPort;

    public RestResourceTools(Cib7McpProperties properties,
                             @Qualifier("cib7McpRestTemplate") RestTemplate restTemplate,
                             VariableRedactionService redactionService) {
        this.properties = properties;
        this.restTemplate = restTemplate;
        this.redactionService = redactionService;
    }

    @McpTool(name = "query_rest_resource",
            description = "Queries a configured REST resource. Only endpoints declared in the application " +
                    "configuration are reachable. For GET: params are forwarded as query parameters. " +
                    "For POST: params are sent as JSON body.")
    public String queryRestResource(
            @McpToolParam(description = "Name of the configured REST resource") String resourceName,
            @McpToolParam(description = "Key-value parameters (query params for GET, JSON body for POST)", required = false) Map<String, String> params) {
        try {
            RestResourceConfig config = findResource(resourceName);
            if (config == null) {
                return "ERROR: Resource '" + resourceName + "' is not configured. Available resources: "
                        + getAvailableResourceNames();
            }

            String url = "http://localhost:" + serverPort + config.getEndpoint();
            String method = config.getMethod() != null ? config.getMethod().toUpperCase() : "GET";

            String responseBody;
            switch (method) {
                case "GET" -> responseBody = executeGet(url, params);
                case "POST" -> responseBody = executePost(url, params);
                default -> {
                    return "ERROR: Unsupported HTTP method: " + method;
                }
            }

            return redactionService.redactJsonResponse(responseBody);
        } catch (RestClientException e) {
            return "ERROR: REST call failed: " + e.getMessage();
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    private String executeGet(String url, Map<String, String> params) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(url);
        if (params != null) {
            params.forEach(builder::queryParam);
        }
        ResponseEntity<String> response = restTemplate.getForEntity(builder.toUriString(), String.class);
        return response.getBody();
    }

    private String executePost(String url, Map<String, String> params) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> request = new HttpEntity<>(params, headers);
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, request, String.class);
        return response.getBody();
    }

    private RestResourceConfig findResource(String name) {
        if (name == null || properties.getResources() == null) {
            return null;
        }
        return properties.getResources().stream()
                .filter(r -> name.equals(r.getName()))
                .findFirst()
                .orElse(null);
    }

    private String getAvailableResourceNames() {
        if (properties.getResources() == null || properties.getResources().isEmpty()) {
            return "(none)";
        }
        return properties.getResources().stream()
                .map(RestResourceConfig::getName)
                .reduce((a, b) -> a + ", " + b)
                .orElse("(none)");
    }
}
