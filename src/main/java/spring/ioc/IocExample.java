package spring.ioc;

/* Описание (2026): маленький граф объектов для урока про IoC: сервис зависит от репозитория,
 * репозиторий — от пула соединений. Без контейнера их собирают вручную:
 *     new ExampleService(new ExampleRepository(new ExamplePool()))
 * С контейнером: container.get(ExampleService.class) — «инверсия управления»: объекты больше
 * не создают свои зависимости сами, их создаёт и связывает контейнер. Это обычные классы,
 * без аннотаций Spring — Container из этого пакета работает без Spring. */
public final class IocExample {

    private IocExample() {
    }

    public static class ExamplePool {
    }

    public static class ExampleRepository {
        private final ExamplePool pool;

        public ExampleRepository(ExamplePool pool) {
            this.pool = pool;
        }

        public ExamplePool getPool() {
            return pool;
        }
    }

    public static class ExampleService {
        private final ExampleRepository repository;

        public ExampleService(ExampleRepository repository) {
            this.repository = repository;
        }

        public ExampleRepository getRepository() {
            return repository;
        }
    }
}
