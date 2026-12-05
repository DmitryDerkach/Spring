package spring.service;

import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import spring.database.entity.Company;
import spring.database.repository.CompanyRepository;
import spring.dto.CompanyReadDto;
import spring.listener.entity.AccessType;
import spring.listener.entity.EntityEvent;

/* Описание (2026): Сервис компаний: читает компанию через Spring Data репозиторий, публикует
 * событие EntityEvent(READ) и отдаёт DTO. */
@Service
@RequiredArgsConstructor
public class CompanyService {

    //private final CrudRepository<Integer, Company> companyRepository;
	private final CompanyRepository companyRepository;
    private final UserService userService;
    private final ApplicationEventPublisher eventPublisher;

    // fix 2026: without a transaction the Hibernate session is closed right after findById(), and
    // EntityListener prints the event -> Company.toString() (Lombok @Data) reads the lazy "locales"
    // -> LazyInitializationException. CompanyServiceIT did not notice it: @IT is @Transactional,
    // so the test itself kept a transaction open. Spring's own @Transactional (not spring.bpp.Transaction).
    @Transactional(readOnly = true)
    public Optional<CompanyReadDto> findById(Integer id) {
        return companyRepository.findById(id)
            .map(entity -> {
                eventPublisher.publishEvent(new EntityEvent(entity, AccessType.READ));
                return new CompanyReadDto(entity.getId());
            });
    }
}
