package spring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import spring.configuration.DatabaseProperties;

/* Описание (2026): Точка входа Spring Boot, как было написано в 2022 году. @SpringBootApplication =
 * @Configuration + @EnableAutoConfiguration + @ComponentScan (сканирует пакет spring и вложенные),
 * @ConfigurationPropertiesScan находит DatabaseProperties. Печатает число описаний бинов, бин pool1 и
 * DatabaseProperties. Весь курс по шагам — CourseRunner. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ApplicationRunner {

    public static void main(String[] args) {
        var context = SpringApplication.run(ApplicationRunner.class, args);
        System.out.println(context.getBeanDefinitionCount());
        System.out.println(context.getBean("pool1"));
        System.out.println(context.getBean(DatabaseProperties.class));
    }
}
