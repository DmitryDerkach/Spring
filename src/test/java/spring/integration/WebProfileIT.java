package spring.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

import spring.database.repository.UserRepository;

/* Описание (2026): тот же контекст, но с профилем web: появляются бины с @Profile("prod|web")
 * (userRepository2) и @Profile("web") (WebConfiguration). Отдельный класс — другой набор профилей
 * означает другой ApplicationContext. */
@SpringBootTest
@ActiveProfiles({"test", "web"})
class WebProfileIT {

    @Autowired
    private ApplicationContext context;

    @Test
    void webProfileBeansExist() {
        assertTrue(context.containsBean("userRepository2"));
        assertEquals(1, context.getBeanNamesForType(web.config.WebConfiguration.class).length);
        var userRepository2 = context.getBean("userRepository2", UserRepository.class);
        // @Bean userRepository2(ConnectionPool pool2): the parameter name picks the pool2 bean
        assertSame(context.getBean("pool2"),
                ReflectionTestUtils.getField((Object) AopTestUtils.getUltimateTargetObject(userRepository2), "connectionPool"));
    }
}
