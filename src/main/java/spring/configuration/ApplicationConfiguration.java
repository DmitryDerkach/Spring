package spring.configuration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import spring.database.pool.ConnectionPool;
import spring.database.repository.UserRepository;
import web.config.WebConfiguration;

/* Описание (2026): Java-конфигурация: бины из @Bean-методов (pool2, pool3, userRepository2,
 * userRepository3), @Scope, @Profile (userRepository2 — только с профилем prod или web),
 * @Import(WebConfiguration). proxyBeanMethods = true: Spring создаёт CGLIB-подкласс конфигурации, и
 * повторный вызов pool3() возвращает тот же бин, а не новый объект. */
@Import(WebConfiguration.class)
@Configuration(proxyBeanMethods = true)
public class ApplicationConfiguration {

    @Bean("pool2")
    @Scope(BeanDefinition.SCOPE_SINGLETON)
    public ConnectionPool pool2(@Value("${db.username}") String username) {
        return new ConnectionPool(username, 20);
    }

    @Bean
    public ConnectionPool pool3() {
        return new ConnectionPool("test-pool", 25);
    }

    @Bean
    @Profile("prod|web")
//    ! & |
    public UserRepository userRepository2(ConnectionPool pool2) {
        return new UserRepository(pool2);
    }

    @Bean
    public UserRepository userRepository3() {
        // 2026: урок про proxyBeanMethods - четыре вызова pool3(), но все они возвращают один и тот же
        // бин pool3: CGLIB-подкласс конфигурации перехватывает вызов и берёт бин из контекста.
        // С proxyBeanMethods = false это были бы четыре новых объекта - обычные вызовы Java,
        // не бины (без @PostConstruct), и userRepository3 получил бы не тот пул, что в контексте.
        var connectionPool1 = pool3();
        var connectionPool2 = pool3();
        var connectionPool3 = pool3();
        return new UserRepository(pool3());
    }
}

