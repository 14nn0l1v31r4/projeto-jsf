package br.com.boxclube;

import org.springframework.boot.SpringApplication;

public class TestBoxclubeApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(BoxclubeApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
