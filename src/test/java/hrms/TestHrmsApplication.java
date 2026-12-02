package hrms;

import org.springframework.boot.SpringApplication;

public class TestHrmsApplication {

	public static void main(String[] args) {
		SpringApplication.from(HrmsApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
