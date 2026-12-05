package spring.service;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import spring.database.repository.UserRepository;
import spring.database.repository.CompanyRepository;

/* Описание (2026): Сервис пользователей из урока про внедрение зависимостей: получает prototype-бин
 * UserRepository и CompanyRepository через конструктор (Lombok @RequiredArgsConstructor). Методов пока
 * нет — в курсе он дальше развивается. */
@RequiredArgsConstructor
@Service
public class UserService {

    private final UserRepository userRepository;
    //private final CrudRepository<Integer, Company> companyRepository;
    private final CompanyRepository companyRepository;

}
