package spring.bpp;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/* Описание (2026): Аннотация-маркер: методы бина выполняются «в транзакции». Обрабатывает
 * TransactionBeanPostProcessor (учебный аналог @Transactional). */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Transaction {
}
