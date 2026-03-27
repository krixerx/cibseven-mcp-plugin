package org.cibseven.mcp.autoconfigure;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import org.cibseven.bpm.engine.HistoryService;
import org.cibseven.bpm.engine.ManagementService;
import org.cibseven.bpm.engine.RuntimeService;
import org.cibseven.mcp.autoconfigure.log.Cib7McpLogAppender;
import org.cibseven.mcp.core.security.VariableRedactionService;
import org.cibseven.mcp.core.tools.IncidentService;
import org.cibseven.mcp.core.tools.ProcessQueryService;
import org.cibseven.mcp.core.tools.WriteOperationService;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.web.client.RestTemplate;

/**
 * Spring Boot auto-configuration for the CIB Seven MCP plugin.
 * Registers core services as Spring beans and enables component scanning
 * for MCP tool adapter classes.
 */
@AutoConfiguration
@ConditionalOnClass(name = "org.cibseven.bpm.engine.ProcessEngine")
@ConditionalOnProperty(prefix = "cib7.mcp", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(Cib7McpProperties.class)
@ComponentScan(basePackages = "org.cibseven.mcp.autoconfigure")
public class Cib7McpAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public VariableRedactionService variableRedactionService(Cib7McpProperties properties) {
        return new VariableRedactionService(properties.getSecurity().getRedactVariablePatterns());
    }

    @Bean
    @ConditionalOnMissingBean
    public ProcessQueryService processQueryService(HistoryService historyService,
                                                   VariableRedactionService variableRedactionService) {
        return new ProcessQueryService(historyService, variableRedactionService);
    }

    @Bean
    @ConditionalOnMissingBean
    public IncidentService incidentService(RuntimeService runtimeService) {
        return new IncidentService(runtimeService);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "cib7.mcp.write-operations", name = "enabled",
            havingValue = "true", matchIfMissing = false)
    public WriteOperationService writeOperationService(ManagementService managementService,
                                                       RuntimeService runtimeService,
                                                       HistoryService historyService) {
        return new WriteOperationService(managementService, runtimeService, historyService);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnClass(name = "ch.qos.logback.classic.LoggerContext")
    public Cib7McpLogAppender cib7McpLogAppender(Cib7McpProperties properties) {
        Cib7McpLogAppender appender = new Cib7McpLogAppender();
        appender.setBufferSize(properties.getLogs().getBufferSize());
        appender.setName("cib7McpLogAppender");

        LoggerContext loggerContext = (LoggerContext) LoggerFactory.getILoggerFactory();
        appender.setContext(loggerContext);
        appender.start();

        Logger rootLogger = loggerContext.getLogger(Logger.ROOT_LOGGER_NAME);
        rootLogger.addAppender(appender);

        return appender;
    }

    @Bean("cib7McpRestTemplate")
    @ConditionalOnMissingBean(name = "cib7McpRestTemplate")
    public RestTemplate cib7McpRestTemplate() {
        return new RestTemplate();
    }
}
