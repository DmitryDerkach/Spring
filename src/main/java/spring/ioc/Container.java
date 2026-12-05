package spring.ioc;

import java.lang.reflect.Constructor;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/* Описание (2026): самый первый урок курса — IoC-контейнер «своими руками», до Spring.
 * В коде 2022 года осталась только заглушка get() { return null; } (урок перезаписан следующими).
 * Дописано: контейнер сам создаёт объект по классу, а зависимости из конструктора создаёт рекурсивно
 * (внедрение через конструктор, Dependency Injection) и хранит по одному экземпляру на класс (singleton).
 * Ровно это, только с конфигурацией, жизненным циклом и прокси, делает ApplicationContext Spring.
 * Пример использования — IocExample и шаг "ioc" в CourseRunner. */
public class Container {

    // 2026: кэш синглтонов: класс -> единственный экземпляр
    private final Map<Class<?>, Object> cache = new HashMap<>();

    public <T> T get(Class<T> clazz) {
        // 2026: дописано вместо "return null"
        Object instance = cache.get(clazz);
        if (instance == null) {
            instance = create(clazz);
            cache.put(clazz, instance);
        }
        return clazz.cast(instance);
    }

    // 2026: берём конструктор с наибольшим числом параметров и создаём каждый параметр через get()
    private Object create(Class<?> clazz) {
        Constructor<?> constructor = Arrays.stream(clazz.getDeclaredConstructors())
                .max((a, b) -> Integer.compare(a.getParameterCount(), b.getParameterCount()))
                .orElseThrow(() -> new IllegalStateException("No constructor in " + clazz));
        Object[] args = Arrays.stream(constructor.getParameterTypes())
                .map(this::get)
                .toArray();
        try {
            constructor.setAccessible(true);
            System.out.println("Container: new " + clazz.getSimpleName() + "(" + args.length + " dependencies)");
            return constructor.newInstance(args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create " + clazz, e);
        }
    }
}
