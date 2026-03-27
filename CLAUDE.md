# CIB Seven MCP Plugin

## Project Overview
Spring Boot starter plugin that embeds an MCP (Model Context Protocol) server into CIB Seven Community Edition. Enables AI clients (Claude Desktop, chatbots) to query live process engine data through structured, discoverable tools.

## Architecture
- **cib7-mcp-core**: Pure Java business logic, no Spring dependency. Contains tool services, models, and redaction logic.
- **cib7-mcp-spring-boot-autoconfigure**: Spring wiring, @McpTool adapters, Logback appender, MCP resources/prompts.
- **cib7-mcp-spring-boot-starter**: Single dependency artifact users add to their POM.

## Tech Stack
- Java 17+
- Spring Boot 3.5.x
- Spring AI 1.1.x (MCP server annotations)
- CIB Seven 2.1.x (org.cibseven.bpm, Camunda 7 API)
- Maven multi-module

## Key Conventions
- CIB Seven engine uses Camunda 7 Java API: `org.camunda.bpm.engine.*`
- Root Java package: `org.cibseven.mcp`
- Core module classes are plain Java (no Spring annotations)
- Autoconfigure module wraps core with @McpTool/@McpResource/@McpPrompt adapters
- All tool responses pass through VariableRedactionService
- Write operations are disabled by default, require `cib7.mcp.write-operations.enabled=true`

## Testing
```bash
mvn verify
```
Integration tests use embedded CIB Seven engine with JUnit 5.

## Building
```bash
mvn clean install
```

## Configuration
All properties under `cib7.mcp.*`. See Cib7McpProperties.java for full reference.
Key properties:
- `cib7.mcp.enabled` (default: true)
- `cib7.mcp.write-operations.enabled` (default: false)
- `cib7.mcp.logs.buffer-size` (default: 2000)
- `cib7.mcp.resources[N].name/description/endpoint/method`
- `cib7.mcp.security.redact-variable-patterns`
