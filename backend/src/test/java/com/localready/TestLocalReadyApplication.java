package com.localready;

import org.springframework.boot.SpringApplication;

public class TestLocalReadyApplication {

	public static void main(String[] args) {
		SpringApplication.from(LocalReadyApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
