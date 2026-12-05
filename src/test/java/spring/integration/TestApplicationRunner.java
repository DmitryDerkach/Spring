package spring.integration;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.SpyBean;

import spring.database.pool.ConnectionPool;

/* Описание (2026): Тестовая конфигурация: @SpyBean pool1 — настоящий бин, обёрнутый в Mockito spy
 * (можно проверять вызовы). Подключается во все интеграционные тесты через @IT. */
@TestConfiguration
public class TestApplicationRunner {

	@SpyBean(name = "pool1")
	private ConnectionPool pool1;
}
