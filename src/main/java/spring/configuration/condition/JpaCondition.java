package spring.configuration.condition;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

/* Описание (2026): Условие для @Conditional: true, если на classpath есть драйвер PostgreSQL. На
 * таких условиях построена вся автоконфигурация Spring Boot (@ConditionalOnClass и т.п.). */
public class JpaCondition implements Condition  {

	@Override
	public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
		
		try {
			context.getClassLoader().loadClass("org.postgresql.Driver");
			return true;
			
		} catch (ClassNotFoundException e) {
			return false;
		}
	}
}
