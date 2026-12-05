package spring.bpp;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/* Описание (2026): Свой BeanPostProcessor: бины с @Transaction заменяет JDK-прокси, который вокруг
 * каждого метода печатает Open transaction / Rollback transaction (при исключении) / Close
 * transaction. Настоящий @Transactional Spring делает то же самое, только открывает и закрывает
 * транзакцию БД. */
@Component
public class TransactionBeanPostProcessor implements BeanPostProcessor {

    private final Map<String, Class<?>> transactionBeans = new HashMap<>();

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        if (bean.getClass().isAnnotationPresent(Transaction.class)) {
            transactionBeans.put(beanName, bean.getClass());
        }
        return bean;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        Class<?> beanClass = transactionBeans.get(beanName);
        if (beanClass != null) {
            return Proxy.newProxyInstance(beanClass.getClassLoader(), beanClass.getInterfaces(),
                    (proxy, method, args) -> {
                        System.out.println("Open transaction");
                        try {
                            return method.invoke(bean, args);
                        // fix 2026: method.invoke wraps the exception of the real method into
                        // InvocationTargetException, and the proxy then threw UndeclaredThrowableException
                        // instead of the original one - unwrap it (see README, "Dynamic proxy").
                        } catch (InvocationTargetException exception) {
							System.out.println("Rollback transaction");
							throw exception.getCause();
						} finally {
                            System.out.println("Close transaction");
                        }
                    });
        }
        return bean;
    }
}
