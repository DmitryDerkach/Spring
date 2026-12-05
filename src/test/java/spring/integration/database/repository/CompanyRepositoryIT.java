package spring.integration.database.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.Optional;

import javax.persistence.EntityManager;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.test.annotation.Commit;
import org.springframework.transaction.support.TransactionTemplate;

import lombok.RequiredArgsConstructor;
import spring.database.entity.Company;
import spring.database.repository.CompanyRepository;
import spring.integration.annotation.IT;

/* Описание (2026): Интеграционные тесты CompanyRepository на живой БД: удаление, запросы по имени,
 * @ElementCollection, сохранение. */
@IT
@RequiredArgsConstructor
// fix 2026: @Commit removed - with it every run really wrote "Apple" into the database (the second run
// failed with a duplicate key) and delete() really deleted data. Now each test is rolled back (@IT is @Transactional).
//@Commit
class CompanyRepositoryIT {

	private final EntityManager entityManager;
	private final TransactionTemplate transactionTemplate;
	
	private final CompanyRepository companyRepository;
	// fix 2026: APPLE_ID = 7 was hard-coded - id of the "Apple" saved by save() after several committed
	// runs on the author's database; on a fresh database there is no company 7. delete() saves its own Apple now.
	//private static final Integer APPLE_ID = 7;
	
	@Test
	void delete() {
		// 2026: the company to delete is created here, in the same (rolled back) transaction
		var apple = companyRepository.saveAndFlush(Company.builder().name("Apple").build());
		final Integer APPLE_ID = apple.getId();
		Optional<Company> maybeCompany = companyRepository.findById(APPLE_ID);
		assertTrue(maybeCompany.isPresent());
		maybeCompany.ifPresent(company -> companyRepository.delete(company));
		//Не забываем сделать flush(), потому что, по-умолчанию метод delete() не вызовется
		//пока у нас не произойдет "коммит" транзакции, либо мы не вызовем flush() явно
		entityManager.flush();
		assertTrue(companyRepository.findById(APPLE_ID).isEmpty());
	}
	
	@Test
	void checkFindByQueries() {
		// 2026: the queries were only executed - now their results are checked too
		assertEquals("Google", companyRepository.findByName("google").map(Company::getName).orElse(null));
		Assertions.assertThat(companyRepository.findAllByNameContainingIgnoreCase("a"))
				.extracting(Company::getName).containsExactlyInAnyOrder("Meta", "Amazon");
	}
	
	@Test
	void findById() {
		transactionTemplate.executeWithoutResult(tx -> {
			Company company = entityManager.find(Company.class, 1);
			assertNotNull(company);
			Assertions.assertThat(company.getLocales()).hasSize(2);
		});
	}
	
    @Test
    void save() {
        var company = Company.builder()
            .name("Apple")
            .locales(Map.of(
                "ru", "Apple описание",
                "en", "Apple description"
            ))
            .build();
        entityManager.persist(company);
        assertNotNull(company.getId());
    }

}
