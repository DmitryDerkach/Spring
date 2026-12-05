package spring;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.boot.Banner;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.ReflectionUtils;

import spring.configuration.ApplicationConfiguration;
import spring.configuration.DatabaseProperties;
import spring.database.entity.Company;
import spring.database.pool.ConnectionPool;
import spring.database.repository.CompanyRepository;
import spring.database.repository.CrudRepository;
import spring.database.repository.UserRepository;
import spring.ioc.Container;
import spring.ioc.IocExample.ExamplePool;
import spring.ioc.IocExample.ExampleRepository;
import spring.ioc.IocExample.ExampleService;
import spring.service.CompanyService;

/* Описание (2026): прогон всего курса по шагам. В 2022 году код каждого урока перезаписывался
 * следующим, и в репозитории остался только итог (ApplicationRunner + классы). Здесь каждая тема курса —
 * отдельный шаг, который поднимает свой ApplicationContext (кроме "ioc") и печатает, что происходит.
 *   java -jar target/spring-course.jar            весь курс по порядку
 *   java -jar target/spring-course.jar bpp        один шаг (имя или номер)
 * Список шагов — STEPS ниже; ./run.sh <шаг> делает то же самое и перед запуском сбрасывает БД. */
public final class CourseRunner {

    private static final String LINE = "=".repeat(100);

    private static final Map<String, Step> STEPS = new LinkedHashMap<>();

    static {
        STEPS.put("ioc", new Step("IoC container by hand (spring.ioc.Container), no Spring yet", CourseRunner::ioc));
        STEPS.put("context", new Step("ApplicationContext, bean lifecycle (@PostConstruct / @PreDestroy) - ApplicationRunner", CourseRunner::context));
        STEPS.put("bfpp", new Step("BeanFactoryPostProcessor: bean definitions before any bean exists", CourseRunner::bfpp));
        STEPS.put("config", new Step("Java configuration: @Bean, @Scope, proxyBeanMethods", CourseRunner::config));
        STEPS.put("profiles", new Step("@Profile and @Conditional", CourseRunner::profiles));
        STEPS.put("properties", new Step("@Value and @ConfigurationProperties (application.yaml)", CourseRunner::properties));
        STEPS.put("bpp", new Step("Own BeanPostProcessors: @InjectBean, @Transaction, @Auditing (JDK proxy)", CourseRunner::bpp));
        STEPS.put("events", new Step("Application events: @EventListener with a SpEL condition", CourseRunner::events));
        STEPS.put("jpa", new Step("Spring Data JPA: query methods, @NamedQuery, @ElementCollection", CourseRunner::jpa));
    }

    private CourseRunner() {
    }

    public static void main(String[] args) {
        List<String> names = new ArrayList<>();
        for (String arg : args) {
            if (arg.startsWith("-")) {
                continue; // --spring.xxx=... are passed to every context
            }
            try {
                names.add(resolve(arg));
            } catch (IllegalArgumentException e) {
                System.err.println(e.getMessage());
                System.exit(1);
            }
        }
        if (names.isEmpty()) {
            names.addAll(STEPS.keySet());
        }
        String[] springArgs = Arrays.stream(args).filter(a -> a.startsWith("-")).toArray(String[]::new);
        List<String> all = new ArrayList<>(STEPS.keySet());
        for (String name : names) {
            Step step = STEPS.get(name);
            System.out.println(LINE);
            System.out.printf("STEP %d/%d: %s - %s%n", all.indexOf(name) + 1, all.size(), name, step.title);
            System.out.println(LINE);
            step.body.accept(springArgs);
            System.out.println();
        }
    }

    private static String resolve(String arg) {
        if (arg.matches("\\d+")) {
            int index = Integer.parseInt(arg) - 1;
            List<String> all = new ArrayList<>(STEPS.keySet());
            if (index >= 0 && index < all.size()) {
                return all.get(index);
            }
        } else if (STEPS.containsKey(arg)) {
            return arg;
        }
        throw new IllegalArgumentException("Unknown step '" + arg + "'. Steps: " + String.join(", ", STEPS.keySet())
                + " (or their numbers 1-" + STEPS.size() + ")");
    }

    /* Контекст курса: тот же ApplicationRunner (@SpringBootApplication), без баннера и с коротким логом,
     * чтобы вывод шагов был читаемым и одинаковым при каждом запуске. */
    private static ConfigurableApplicationContext start(String[] args, String profiles, String... properties) {
        List<String> props = new ArrayList<>(List.of(
                "logging.level.root=WARN",
                "logging.level.spring=INFO",
                "logging.pattern.console=%-5level %logger{0} : %msg%n"));
        props.addAll(List.of(properties));
        // as command line arguments: they override application.yaml (builder.properties(...) would not),
        // the arguments given to CourseRunner come last and override these
        List<String> allArgs = new ArrayList<>();
        props.forEach(p -> allArgs.add("--" + p));
        allArgs.addAll(List.of(args));
        SpringApplicationBuilder builder = new SpringApplicationBuilder(ApplicationRunner.class)
                .bannerMode(Banner.Mode.OFF)
                .logStartupInfo(false);
        if (profiles != null) {
            builder.profiles(profiles.split(","));
        }
        System.out.println("--- starting ApplicationContext" + (profiles == null ? "" : " (profiles: " + profiles + ")"));
        ConfigurableApplicationContext context = builder.run(allArgs.toArray(String[]::new));
        System.out.println("--- context started");
        return context;
    }

    // reads a private field (the course classes have no getters for it); a Spring proxy is unwrapped
    // first - the proxy object has its own, empty copy of the fields
    private static Object field(Object bean, String name) {
        Object target = AopProxyUtils.getSingletonTarget(bean);
        if (target == null) {
            target = bean;
        }
        var field = ReflectionUtils.findField(target.getClass(), name);
        ReflectionUtils.makeAccessible(field);
        return ReflectionUtils.getField(field, target);
    }

    private static void close(ConfigurableApplicationContext context) {
        System.out.println("--- closing ApplicationContext (@PreDestroy)");
        context.close();
    }

    // ---------------------------------------------------------------- steps

    private static void ioc(String[] args) {
        System.out.println("Without a container: new ExampleService(new ExampleRepository(new ExamplePool()))");
        var manual = new ExampleService(new ExampleRepository(new ExamplePool()));
        System.out.println("  " + manual.getClass().getSimpleName() + " created by hand");

        System.out.println("With the container: container.get(ExampleService.class)");
        var container = new Container();
        var service = container.get(ExampleService.class);
        var again = container.get(ExampleService.class);
        var pool = container.get(ExamplePool.class);
        System.out.println("  same ExampleService twice (singleton): " + (service == again));
        System.out.println("  the pool inside the service is the container's pool: " + (service.getRepository().getPool() == pool));
    }

    private static void context(String[] args) {
        try (var context = start(args, null)) {
            // the same three lines the original ApplicationRunner prints
            System.out.println("context.getBeanDefinitionCount() = " + context.getBeanDefinitionCount());
            System.out.println("context.getBean(\"pool1\") = " + context.getBean("pool1"));
            System.out.println("context.getBean(DatabaseProperties.class) = " + context.getBean(DatabaseProperties.class));
            System.out.println("--- closing ApplicationContext (@PreDestroy)");
        }
    }

    private static void bfpp(String[] args) {
        var context = start(args, null, "course.show-bean-definitions=true");
        close(context);
    }

    private static void config(String[] args) {
        var context = start(args, null);
        var configuration = context.getBean(ApplicationConfiguration.class);
        System.out.println("ApplicationConfiguration bean class: " + configuration.getClass().getName());
        System.out.println("  CGLIB subclass because of @Configuration(proxyBeanMethods = true): "
                + configuration.getClass().getName().contains("$$"));

        for (String name : context.getBeanNamesForType(ConnectionPool.class)) {
            System.out.println("ConnectionPool bean '" + name + "': " + context.getBean(name));
        }

        var userRepository3 = context.getBean("userRepository3", UserRepository.class);
        System.out.println("UserRepository bean class: " + userRepository3.getClass().getName());
        System.out.println("  also a CGLIB subclass: every @Repository gets a proxy that translates exceptions"
                + " into Spring's DataAccessException (PersistenceExceptionTranslationPostProcessor)");
        Object poolOf3 = field(userRepository3, "connectionPool");
        System.out.println("userRepository3() calls pool3() four times, but gets the pool3 bean: "
                + (poolOf3 == context.getBean("pool3")));
        System.out.println("  (Spring intercepts pool3() in the CGLIB subclass and returns the singleton)");

        var first = context.getBean("userRepository", UserRepository.class);
        var second = context.getBean("userRepository", UserRepository.class);
        System.out.println("@Scope(prototype) UserRepository: getBean twice -> different objects: " + (first != second));
        System.out.println("  its pool is @Qualifier(\"pool2\"): "
                + (field(first, "connectionPool") == context.getBean("pool2")));
        System.out.println("Singleton pool1: getBean twice -> the same object: "
                + (context.getBean("pool1") == context.getBean("pool1")));
        close(context);
    }

    private static void profiles(String[] args) {
        for (String profiles : new String[] {null, "web"}) {
            var context = start(args, profiles);
            System.out.println("active profiles: " + Arrays.toString(context.getEnvironment().getActiveProfiles()));
            System.out.println("  @Profile(\"prod|web\") userRepository2 exists: " + context.containsBean("userRepository2"));
            System.out.println("  @Profile(\"web\") WebConfiguration exists: "
                    + (context.getBeanNamesForType(web.config.WebConfiguration.class).length > 0));
            System.out.println("  @Conditional(JpaCondition) JpaConfiguration exists (org.postgresql.Driver is on the classpath): "
                    + context.containsBean("jpaConfiguration"));
            close(context);
        }
    }

    private static void properties(String[] args) {
        var context = start(args, null);
        System.out.println("@Value(\"${db.username}\") / @Value(\"${db.pool.size}\") -> pool1 = " + context.getBean("pool1"));
        System.out.println("@Value(\"${db.username}\") in @Bean pool2(...) -> pool2 = " + context.getBean("pool2"));
        var properties = context.getBean(DatabaseProperties.class);
        System.out.println("@ConfigurationProperties(prefix = \"db\") + @ConstructorBinding, immutable (Lombok @Value):");
        System.out.println("  username = " + properties.getUsername() + ", url = " + properties.getUrl());
        System.out.println("  pool = " + properties.getPool());
        System.out.println("  pools (yaml list) = " + properties.getPools());
        System.out.println("  properties (yaml map) = " + properties.getProperties());
        close(context);
    }

    @SuppressWarnings("unchecked")
    private static void bpp(String[] args) {
        var context = start(args, null);
        var repository = (CrudRepository<Integer, Company>) context.getBean("companyCrudRepository");
        System.out.println("bean 'companyCrudRepository' is " + repository.getClass().getName()
                + " (a JDK proxy, not CompanyCrudRepository itself)");
        System.out.println("--- repository.findById(1):");
        var company = repository.findById(1);
        System.out.println("--- result: " + company.map(Company::getName).orElse("<empty>"));
        System.out.println("--- repository.delete(null) - the real method throws:");
        try {
            repository.delete(null);
        } catch (IllegalArgumentException e) {
            System.out.println("--- caught " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        close(context);
    }

    private static void events(String[] args) {
        var context = start(args, null);
        var companyService = context.getBean(CompanyService.class);
        System.out.println("--- companyService.findById(1): publishes EntityEvent(READ), EntityListener accepts it");
        System.out.println("--- result: " + companyService.findById(1));
        System.out.println("--- companyService.findById(999): no company -> no event");
        System.out.println("--- result: " + companyService.findById(999));
        close(context);
    }

    private static void jpa(String[] args) {
        var context = start(args, null);
        var companyRepository = context.getBean(CompanyRepository.class);
        System.out.println("--- companyRepository.findByName(\"google\") -> @NamedQuery \"Company.findByName\" (lower(...) = lower(...)):");
        System.out.println("--- result: " + companyRepository.findByName("google").map(Company::getName).orElse("<empty>"));
        System.out.println("--- companyRepository.findAllByNameContainingIgnoreCase(\"a\") -> query derived from the method name:");
        List<String> names = new ArrayList<>();
        companyRepository.findAllByNameContainingIgnoreCase("a").forEach(c -> names.add(c.getName()));
        System.out.println("--- result: " + names);
        System.out.println("--- @ElementCollection Company.locales (table company_locales), read inside a transaction"
                + " (TransactionTemplate) - the collection is lazy:");
        var transactionTemplate = context.getBean(TransactionTemplate.class);
        transactionTemplate.executeWithoutResult(tx -> companyRepository.findById(1)
                .ifPresent(c -> System.out.println("--- result: " + c.getName() + " locales = " + new TreeMap<>(c.getLocales()))));
        close(context);
    }

    private static final class Step {
        private final String title;
        private final Consumer<String[]> body;

        private Step(String title, Consumer<String[]> body) {
            this.title = title;
            this.body = body;
        }
    }
}
