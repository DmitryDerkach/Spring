package spring.database.repository;

import java.util.Optional;

/* Описание (2026): свой интерфейс репозитория из ранних уроков курса — до перехода на Spring Data JPA.
 * От него в коде 2022 года остались закомментированные строки
 * "private final CrudRepository<Integer, Company> companyRepository" (CompanyService, UserService,
 * CompanyServiceTest). Восстановлен, чтобы снова показать свои BeanPostProcessor'ы:
 * JDK Proxy умеет проксировать только интерфейсы — поэтому нужен интерфейс.
 * Не путать с org.springframework.data.repository.CrudRepository (Spring Data). */
public interface CrudRepository<K, E> {

	Optional<E> findById(K id);

	void delete(E entity);
}
