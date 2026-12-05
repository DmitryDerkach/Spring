package spring.ioc;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import spring.ioc.IocExample.ExamplePool;
import spring.ioc.IocExample.ExampleRepository;
import spring.ioc.IocExample.ExampleService;

/* Описание (2026): модульный тест своего IoC-контейнера (без Spring): создаёт граф зависимостей
 * через конструкторы и хранит по одному экземпляру на класс. */
class ContainerTest {

    @Test
    void createsTheWholeGraph() {
        var container = new Container();
        var service = container.get(ExampleService.class);
        assertSame(container.get(ExampleRepository.class), service.getRepository());
        assertSame(container.get(ExamplePool.class), service.getRepository().getPool());
    }

    @Test
    void singletonPerContainer() {
        var container = new Container();
        assertSame(container.get(ExampleService.class), container.get(ExampleService.class));
        assertNotSame(container.get(ExampleService.class), new Container().get(ExampleService.class));
    }
}
