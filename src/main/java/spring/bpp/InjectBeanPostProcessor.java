package spring.bpp;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;

import java.util.Arrays;

/* Описание (2026): Свой BeanPostProcessor: до инициализации бина находит поля с @InjectBean и
 * рефлексией записывает в них бины из ApplicationContext. Сам контекст получает через
 * ApplicationContextAware. Именно так AutowiredAnnotationBeanPostProcessor Spring обрабатывает
 * @Autowired. */
@Component
public class InjectBeanPostProcessor implements BeanPostProcessor, ApplicationContextAware {

    private ApplicationContext applicationContext;

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        Arrays.stream(bean.getClass().getDeclaredFields())
                .filter(field -> field.isAnnotationPresent(InjectBean.class))
                .forEach(field -> {
                    // fix 2026: getBean(type) fails with NoUniqueBeanDefinitionException when there are
                    // several beans of the type (ConnectionPool: pool1, pool2, pool3) - then take the
                    // bean whose name equals the field name, the same rule @Autowired uses.
                    Object beanToInject = applicationContext.getBeanNamesForType(field.getType()).length > 1
                            && applicationContext.containsBean(field.getName())
                            ? applicationContext.getBean(field.getName(), field.getType())
                            : applicationContext.getBean(field.getType());
                    ReflectionUtils.makeAccessible(field);
                    ReflectionUtils.setField(field, bean, beanToInject);
                });

        return bean;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        return bean;
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }
}
