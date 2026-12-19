package io.querywatch.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import javax.sql.DataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;

@Configuration
public class MonitoringConfig {
    @Bean
    @ConditionalOnProperty(name = "querywatch.demo-mode", havingValue = "false")
    public DataSource monitoringDataSource(
            @Value("${querywatch.datasource.url}") String url,
            @Value("${querywatch.datasource.username}") String username,
            @Value("${querywatch.datasource.password}") String password,
            @Value("${querywatch.datasource.driver-class-name:com.microsoft.sqlserver.jdbc.SQLServerDriver}") String driver) {
        return DataSourceBuilder.create()
                .driverClassName(driver)
                .url(url)
                .username(username)
                .password(password)
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "querywatch.demo-mode", havingValue = "false")
    public JdbcTemplate monitoringJdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
