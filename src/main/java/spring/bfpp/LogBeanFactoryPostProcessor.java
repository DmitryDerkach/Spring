package spring.bfpp;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.config.ConstructorArgumentValues;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.Ordered;
import org.springframework.core.PriorityOrdered;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/* Описание (2026): BeanFactoryPostProcessor вызывается, когда Spring уже прочитал описания всех бинов
 * (BeanDefinition: класс, scope, аргументы конструктора), но ещё не создал ни одного бина.
 * Здесь можно прочитать и даже изменить эти описания. PriorityOrdered + HIGHEST_PRECEDENCE —
 * этот BFPP вызывается раньше VerifyPropertyBeanFactoryPostProcessor (тот только Ordered).
 * В 2022 году цикл был пустым (TODO из урока) — дописан вывод, чтобы это было видно. */
@Component
public class LogBeanFactoryPostProcessor implements BeanFactoryPostProcessor, PriorityOrdered, EnvironmentAware {

    // 2026: подробный список печатается только в шаге "bfpp" курса (course.show-bean-definitions=true)
    private boolean showBeanDefinitions;

    @Override
    public void setEnvironment(Environment environment) {
        showBeanDefinitions = environment.getProperty("course.show-bean-definitions", Boolean.class, false);
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException {
        // 2026: сводка — бинов ещё нет, есть только их описания
        System.out.println("LogBeanFactoryPostProcessor (PriorityOrdered, HIGHEST_PRECEDENCE): "
                + beanFactory.getBeanDefinitionCount() + " bean definitions, "
                + beanFactory.getSingletonCount() + " singletons created so far");
        for (String beanDefinitionName : beanFactory.getBeanDefinitionNames()) {
            var beanDefinition = beanFactory.getBeanDefinition(beanDefinitionName);
            // 2026: печатаем описания бинов самого курса (пакеты spring.* и web.*), без бинов Spring Boot
            String source = beanDefinition.getBeanClassName() != null
                    ? beanDefinition.getBeanClassName()
                    : beanDefinition.getFactoryBeanName() + "." + beanDefinition.getFactoryMethodName() + "()";
            if (showBeanDefinitions && (source.startsWith("spring.") || source.startsWith("web.")
                    || "applicationConfiguration".equals(beanDefinition.getFactoryBeanName()))) {
                System.out.printf("  %-40s scope=%-9s %s%n", beanDefinitionName,
                        beanDefinition.getScope().isEmpty() ? "singleton" : beanDefinition.getScope(), source);
            }
            var genericArgumentValues = beanDefinition.getConstructorArgumentValues().getGenericArgumentValues();
            for (ConstructorArgumentValues.ValueHolder genericArgumentValue : genericArgumentValues) {
                // TODO: 20.11.2021 set get
                // 2026: здесь можно было бы прочитать/подменить аргумент конструктора:
                // genericArgumentValue.getValue() / genericArgumentValue.setValue(...)
                System.out.println("  " + beanDefinitionName + " constructor argument: " + genericArgumentValue.getValue());
            }
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
