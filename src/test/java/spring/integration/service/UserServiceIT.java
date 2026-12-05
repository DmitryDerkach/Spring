package spring.integration.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;

import lombok.RequiredArgsConstructor;
import spring.database.pool.ConnectionPool;
import spring.integration.annotation.IT;
import spring.service.UserService;

/* Описание (2026): Интеграционный тест UserService: контекст поднимается, pool1 — spy из
 * TestApplicationRunner. */
@IT
@RequiredArgsConstructor
public class UserServiceIT {
	
	private final UserService userService;
	private final ConnectionPool pool1;
	
	@Test
	void test() {
		// 2026: the test was empty - now it checks what it was about: the context starts, UserService is
		// created, and pool1 is the Mockito spy from TestApplicationRunner (@SpyBean)
		org.junit.jupiter.api.Assertions.assertNotNull(userService);
		org.junit.jupiter.api.Assertions.assertTrue(org.mockito.Mockito.mockingDetails(pool1).isSpy());
	}
}
