package spring.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/* Описание (2026): DTO для чтения компании — то, что сервис отдаёт наружу вместо сущности. */
@Data
@AllArgsConstructor
public class CompanyReadDto {
	
	private final Integer id;
	
}
