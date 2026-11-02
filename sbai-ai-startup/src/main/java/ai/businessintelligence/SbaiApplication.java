package ai.businessintelligence;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SbaiApplication {
    public static void main(String[] args) {
        SpringApplication.run(SbaiApplication.class, args);
    }
}
