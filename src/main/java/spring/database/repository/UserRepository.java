package spring.database.repository;

import lombok.RequiredArgsConstructor;
import spring.database.pool.ConnectionPool;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Repository;

/* Описание (2026): Репозиторий пользователей из уроков про бины: @Scope(prototype) — новый объект
 * на каждый getBean/внедрение; пул выбирается по имени @Qualifier("pool2"). Как любой @Repository,
 * получает от Spring прокси для перевода исключений. */
@Repository
@Scope(BeanDefinition.SCOPE_PROTOTYPE)
public class UserRepository {

	private final ConnectionPool connectionPool;
	
	public UserRepository(@Qualifier("pool2") ConnectionPool connectionPool) {
		this.connectionPool = connectionPool;
	}
    
}

