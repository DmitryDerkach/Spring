package spring.database.entity;

import java.io.Serializable;

/* Описание (2026): Общий интерфейс сущностей с идентификатором (тип id — параметр T). */
public interface BaseEntity<T extends Serializable> {

	T getId();
	
	void setId(T id);
	
}
