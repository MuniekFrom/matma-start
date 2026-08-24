package pl.matematykapodstawowka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MatematykaPodstawowkaApplication {

	public static void main(String[] args) {
		SpringApplication.run(MatematykaPodstawowkaApplication.class, args);
	}

}
