package br.com.boxclube.bdd;

import br.com.boxclube.TestcontainersConfiguration;
import com.github.tomakehurst.wiremock.WireMockServer;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
public class CucumberSpringConfiguration {

	public static final WireMockServer WIREMOCK = new WireMockServer(wireMockConfig().dynamicPort());

	static {
		WIREMOCK.start();
		Runtime.getRuntime().addShutdownHook(new Thread(WIREMOCK::stop));
	}

	@DynamicPropertySource
	static void configureGateway(DynamicPropertyRegistry registry) {
		registry.add("app.gateway.base-url", WIREMOCK::baseUrl);
	}
}
