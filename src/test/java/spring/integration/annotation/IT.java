// fix 2026: package "annotattion" -> "annotation" (typo)
package spring.integration.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import spring.integration.TestApplicationRunner;

/* Описание (2026): Своя мета-аннотация для интеграционных тестов: @SpringBootTest + профиль test +
 * @Transactional (каждый тест в транзакции, которая в конце откатывается). */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ActiveProfiles("test")
@Transactional
@SpringBootTest (classes = TestApplicationRunner.class)
public @interface IT {

}
