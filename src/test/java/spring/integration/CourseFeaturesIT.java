package spring.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import javax.persistence.EntityManagerFactory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.TestConstructor.AutowireMode;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import spring.configuration.DatabaseProperties;
import spring.database.entity.Company;
import spring.database.repository.CrudRepository;
import spring.database.repository.UserRepository;
import spring.integration.annotation.IT;
import spring.service.CompanyService;

/* Описание (2026): тесты на то, что показывает курс (CourseRunner) и что исправлено в 2026 году:
 * proxyBeanMethods, prototype, @Qualifier, профили, @Conditional, @ConfigurationProperties,
 * свои BeanPostProcessor'ы (@InjectBean, @Transaction, @Auditing), события, настройки Hibernate из yaml. */
@IT
@ExtendWith(OutputCaptureExtension.class)
@TestConstructor(autowireMode = AutowireMode.ALL)
@RequiredArgsConstructor
class CourseFeaturesIT {

    private final ApplicationContext context;
    private final CompanyService companyService;
    private final DatabaseProperties databaseProperties;
    private final EntityManagerFactory entityManagerFactory;

    // fields of beans that Spring wrapped into a proxy are read from the real object
    private static Object field(Object bean, String name) {
        return ReflectionTestUtils.getField((Object) AopTestUtils.getUltimateTargetObject(bean), name);
    }

    @Test
    void proxyBeanMethodsReturnsTheSameBean() {
        // userRepository3() calls pool3() four times - the CGLIB configuration returns the pool3 bean
        var userRepository3 = context.getBean("userRepository3", UserRepository.class);
        assertSame(context.getBean("pool3"), field(userRepository3, "connectionPool"));
        assertTrue(context.getBean("applicationConfiguration").getClass().getName().contains("$$"));
    }

    @Test
    void prototypeScopeAndQualifier() {
        var first = context.getBean("userRepository", UserRepository.class);
        var second = context.getBean("userRepository", UserRepository.class);
        assertNotSame(first, second);
        assertSame(context.getBean("pool2"), field(first, "connectionPool"));
        assertSame(context.getBean("pool1"), context.getBean("pool1"));
    }

    @Test
    void profileAndCondition() {
        // tests run with the "test" profile only: no prod/web beans, JpaCondition is true
        assertFalse(context.containsBean("userRepository2"));
        assertEquals(0, context.getBeanNamesForType(web.config.WebConfiguration.class).length);
        assertTrue(context.containsBean("jpaConfiguration"));
    }

    @Test
    void configurationPropertiesWithTestProfile() {
        // application-test.yaml overrides db.username / db.password, the rest comes from application.yaml
        assertEquals("test", databaseProperties.getUsername());
        assertEquals("test", databaseProperties.getPassword());
        assertEquals(12, databaseProperties.getPool().getSize());
        assertEquals(3, databaseProperties.getPools().size());
        assertEquals(123, databaseProperties.getProperties().get("first"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void injectBeanChoosesTheBeanByFieldNameWhenTheTypeIsAmbiguous(CapturedOutput output) {
        // three ConnectionPool beans: getBean(type) alone failed with NoUniqueBeanDefinitionException
        // (the whole context did not start). The bean is our own JDK proxy, so the field is checked
        // through the log line of findById: pool1 has username "test" (application-test.yaml), size 12
        var repository = (CrudRepository<Integer, Company>) context.getBean("companyCrudRepository");
        repository.findById(1);
        assertThat(output.getOut())
                .contains("pool1 injected by @InjectBean: ConnectionPool [username=test, poolSize=12]");
    }

    @Test
    @SuppressWarnings("unchecked")
    void transactionAndAuditingProxies(CapturedOutput output) {
        var repository = (CrudRepository<Integer, Company>) context.getBean("companyCrudRepository");
        assertTrue(Proxy.isProxyClass(repository.getClass()));

        assertEquals("Google", repository.findById(1).map(Company::getName).orElse(null));
        assertThat(output.getOut()).contains("Open transaction", "Audit method: findById", "Time execution: ",
                "Close transaction");
        assertThat(output.getOut()).doesNotContain("Rollback transaction");
    }

    @Test
    @SuppressWarnings("unchecked")
    void proxyRethrowsTheOriginalException(CapturedOutput output) {
        var repository = (CrudRepository<Integer, Company>) context.getBean("companyCrudRepository");
        // before the fix: UndeclaredThrowableException (InvocationTargetException was rethrown as is)
        var exception = assertThrows(IllegalArgumentException.class, () -> repository.delete(null));
        assertEquals("Company must not be null", exception.getMessage());
        assertThat(output.getOut()).contains("Rollback transaction", "Close transaction");
    }

    @Test
    void eventListenerAcceptsReadEvents(CapturedOutput output) {
        assertTrue(companyService.findById(1).isPresent());
        assertThat(output.getOut()).contains("Entity: spring.listener.entity.EntityEvent[source=Company(id=1, name=Google");
    }

    @Test
    void noEventWithoutCompany(CapturedOutput output) {
        assertTrue(companyService.findById(999).isEmpty());
        assertThat(output.getOut()).doesNotContain("Entity: ");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void findByIdWorksOutsideOfATestTransaction() {
        // @IT opens a transaction for every test, which hid a LazyInitializationException:
        // EntityListener prints Company.toString() with the lazy "locales" after the session was closed
        assertDoesNotThrow(() -> companyService.findById(1));
    }

    @Test
    void hibernatePropertiesFromYamlAreApplied() {
        // the keys were indented wrongly in 2022 - validate and format_sql never reached Hibernate
        var properties = entityManagerFactory.getProperties();
        assertEquals("validate", properties.get("hibernate.hbm2ddl.auto"));
        assertEquals("true", String.valueOf(properties.get("hibernate.format_sql")));
    }
}
