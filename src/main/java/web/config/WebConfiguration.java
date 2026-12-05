package web.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/* Описание (2026): Пустая конфигурация под профиль web (@Profile): заготовка к веб-части курса,
 * создаётся только с --spring.profiles.active=web. Подключена в ApplicationConfiguration через
 * @Import. */
@Profile("web")
@Configuration
public class WebConfiguration {

}
