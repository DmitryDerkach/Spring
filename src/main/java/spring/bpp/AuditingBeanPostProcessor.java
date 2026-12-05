package spring.bpp;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/* Описание (2026): Свой BeanPostProcessor: до инициализации запоминает классы бинов с @Auditing,
 * после инициализации подменяет бин JDK-прокси, который печатает имя метода и время выполнения. Класс
 * запоминается заранее, потому что в after-методе бин может быть уже прокси другого BPP
 * (TransactionBeanPostProcessor). Так же Spring делает свои аспекты (@Transactional, @Cacheable,
 * @Async), только через CGLIB/AOP. */
@Component
public class AuditingBeanPostProcessor implements BeanPostProcessor {

    private final Map<String, Class<?>> auditBeans = new HashMap<>();

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        if (bean.getClass().isAnnotationPresent(Auditing.class)) {
            auditBeans.put(beanName, bean.getClass());
        }
        return bean;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        Class<?> beanClass = auditBeans.get(beanName);
        if (beanClass != null) {
            return Proxy.newProxyInstance(beanClass.getClassLoader(), beanClass.getInterfaces(),
                    (proxy, method, args) -> {
                        System.out.println("Audit method: " + method.getName());
                        var startTime = System.nanoTime();
                        try {
                            return method.invoke(bean, args);
                        // fix 2026: unwrap the exception of the real method (see TransactionBeanPostProcessor)
                        } catch (InvocationTargetException exception) {
                            throw exception.getCause();
                        } finally {
                            System.out.println("Time execution: " + (System.nanoTime() - startTime));
                        }
                    });
        }
        return bean;
    }
}
