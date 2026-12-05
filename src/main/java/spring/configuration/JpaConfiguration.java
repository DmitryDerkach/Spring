package spring.configuration;

import javax.annotation.PostConstruct;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

import lombok.extern.slf4j.Slf4j;
import spring.configuration.condition.JpaCondition;

/* Описание (2026): Конфигурация, которая создаётся только при выполнении условия JpaCondition
 * (@Conditional). Печатает в лог «Jpa Configuration is enabled». */
@Slf4j
@Conditional(JpaCondition.class)
@Configuration
public class JpaConfiguration {
	
//	@Bean
//	@ConfigurationProperties(prefix = "db")
//	public DatabaseProperties databaseProperties() {
//		return new DatabaseProperties();
//	}
	
	
	@PostConstruct
	void init() {
		log.info("Jpa Configuration is enabled");
	}
}
