package spring.database.repository;

import java.util.Optional;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import spring.bpp.Auditing;
import spring.bpp.InjectBean;
import spring.bpp.Transaction;
import spring.database.entity.Company;
import spring.database.pool.ConnectionPool;

/* Описание (2026): репозиторий компаний «по-старому» (свой CrudRepository) — восстановлен, чтобы ожили
 * аннотации @Transaction, @Auditing и @InjectBean, которые в коде 2022 года были написаны,
 * но ни на одном классе не стояли (их BeanPostProcessor'ы работали вхолостую).
 * - @InjectBean: поле pool1 заполняет InjectBeanPostProcessor (рефлексией, как @Autowired);
 * - @Transaction и @Auditing: TransactionBeanPostProcessor и AuditingBeanPostProcessor подменяют бин
 *   JDK-прокси, который печатает "Open/Close transaction" и время выполнения метода.
 * Сами данные берёт из Spring Data репозитория CompanyRepository.
 * @Component, а не @Repository: на @Repository Spring сам вешает ещё один прокси (перевод исключений
 * в DataAccessException), и IllegalArgumentException из delete(null) приходил бы уже другим исключением. */
@Slf4j
@Transaction
@Auditing
@Component
public class CompanyCrudRepository implements CrudRepository<Integer, Company> {

	@InjectBean
	private ConnectionPool pool1;

	private final CompanyRepository companyRepository;

	public CompanyCrudRepository(CompanyRepository companyRepository) {
		this.companyRepository = companyRepository;
	}

	@Override
	public Optional<Company> findById(Integer id) {
		log.info("findById method... (pool1 injected by @InjectBean: {})", pool1);
		return companyRepository.findById(id);
	}

	@Override
	public void delete(Company entity) {
		log.info("delete method...");
		if (entity == null) {
			throw new IllegalArgumentException("Company must not be null");
		}
		companyRepository.delete(entity);
	}
}
