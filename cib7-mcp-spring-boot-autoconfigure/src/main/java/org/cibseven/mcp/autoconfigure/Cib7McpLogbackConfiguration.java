package org.cibseven.mcp.autoconfigure;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import org.cibseven.mcp.autoconfigure.log.Cib7McpLogAppender;
import org.cibseven.mcp.autoconfigure.tools.LogQueryTools;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Logback-specific configuration, isolated in its own class so that the Logback
 * imports do not cause {@link NoClassDefFoundError} when Logback is absent
 * (e.g. when the host application uses Log4j2).
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = "ch.qos.logback.classic.LoggerContext")
public class Cib7McpLogbackConfiguration {

    @Bean
    @ConditionalOnMissingBean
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

    @Bean
    @ConditionalOnMissingBean
    public LogQueryTools logQueryTools(Cib7McpLogAppender logAppender, Cib7McpProperties properties) {
        return new LogQueryTools(logAppender, properties);
    }
}
