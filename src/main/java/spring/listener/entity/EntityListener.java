package spring.listener.entity;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/* Описание (2026): Слушатель событий: @EventListener с SpEL-условием — метод вызывается только для
 * событий с accessType READ. */
@Component
public class EntityListener {

	@EventListener(condition = "#root.args[0].accessType.name() == 'READ'")
	public void acceptEntity(EntityEvent entityEvent) {
		// fix 2026: не было пробела ("Entityspring.listener...")
		System.out.println("Entity: " + entityEvent);
	}
}
