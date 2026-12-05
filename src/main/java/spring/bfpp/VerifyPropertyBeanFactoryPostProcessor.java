package spring.bfpp;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/* Описание (2026): второй BeanFactoryPostProcessor — показывает порядок: Ordered с order = 0
 * вызывается после всех PriorityOrdered (LogBeanFactoryPostProcessor). */
@Component
public class VerifyPropertyBeanFactoryPostProcessor implements BeanFactoryPostProcessor, Ordered {

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException {
        // 2026: было System.out.println() - пустая строка; теперь видно, что этот BFPP идёт вторым
        System.out.println("VerifyPropertyBeanFactoryPostProcessor (Ordered, order = 0): called after LogBeanFactoryPostProcessor");
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
