package br.com.boxclube.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "br.com.boxclube", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

	@ArchTest
	static final ArchRule domain_must_not_depend_on_frameworks_or_infrastructure =
			noClasses()
					.that().resideInAPackage("..domain..")
					.should().dependOnClassesThat().resideInAnyPackage(
							"org.springframework..",
							"jakarta.persistence..",
							"..infrastructure..",
							"..application.."
					)
					.allowEmptyShould(true);

	@ArchTest
	static final ArchRule application_must_not_depend_on_infrastructure =
			noClasses()
					.that().resideInAPackage("..application..")
					.should().dependOnClassesThat().resideInAnyPackage(
							"..infrastructure..",
							"jakarta.persistence..",
							"org.springframework.web..",
							"org.springframework.amqp..",
							"org.springframework.data.."
					)
					.allowEmptyShould(true);
}
