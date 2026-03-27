package org.cibseven.mcp.core.model;

/**
 * Configuration for an exposed REST resource. Mutable bean with a default constructor
 * to support property binding in Spring and other frameworks.
 */
public class RestResourceConfig {

    private String name;
    private String description;
    private String endpoint;
    private String method;

    public RestResourceConfig() {
    }

    public RestResourceConfig(String name, String description, String endpoint, String method) {
        this.name = name;
        this.description = description;
        this.endpoint = endpoint;
        this.method = method;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    @Override
    public String toString() {
        return "RestResourceConfig{name='" + name + "', endpoint='" + endpoint + "', method='" + method + "'}";
    }
}
