package spring.listener.entity;

import java.util.EventObject;

import lombok.Getter;

/* Описание (2026): Событие приложения: сущность (source) и тип доступа. Публикуется через
 * ApplicationEventPublisher (CompanyService). */
public class EntityEvent extends EventObject {
	
	@Getter
	private final AccessType accessType;

	public EntityEvent(Object entity, AccessType accessType) {
		super(entity);
		this.accessType = accessType;
	}
	
}
