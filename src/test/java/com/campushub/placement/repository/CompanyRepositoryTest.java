package com.campushub.placement.repository;

import com.campushub.placement.entity.Company;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:company_repository;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class CompanyRepositoryTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private CompanyRepository companyRepository;

    @Test
    void flywayShouldApplyCompanySchema() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("2");
    }

    @Test
    void shouldFindCompaniesByNameIgnoringCase() {
        seedCompany("OpenAI", "https://openai.com", "Artificial Intelligence");
        seedCompany("Infosys", "https://infosys.com", "Information Technology");

        var result = companyRepository.findByNameContainingIgnoreCase(
                "open",
                PageRequest.of(0, 10, Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"))));

        assertThat(result.getContent())
                .extracting(Company::getName)
                .containsExactly("OpenAI");
    }

    @Test
    void shouldReturnEmptyPageForMissingSearch() {
        seedCompany("OpenAI", "https://openai.com", "Artificial Intelligence");

        var result = companyRepository.findByNameContainingIgnoreCase(
                "missing",
                PageRequest.of(0, 10, Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"))));

        assertThat(result).isEmpty();
    }

    @Test
    void shouldUseStableAlphabeticalOrdering() {
        seedCompany("Zoho", "https://zoho.com", "Software");
        seedCompany("Accenture", "https://accenture.com", "Consulting");

        var result = companyRepository.findAll(
                PageRequest.of(0, 10, Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"))));

        assertThat(result.getContent())
                .extracting(Company::getName)
                .containsExactly("Accenture", "Zoho");
    }

    private Company seedCompany(String name, String website, String industry) {
        Company company = new Company();
        company.setName(name);
        company.setWebsite(website);
        company.setIndustry(industry);
        company.setDescription(name + " placement preparation profile.");
        return companyRepository.saveAndFlush(company);
    }
}
