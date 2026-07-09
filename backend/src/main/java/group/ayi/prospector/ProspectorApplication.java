package group.ayi.prospector;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Core.
 *
 * <p>Spring Boot is the delivery layer only. The domain and the Engines are plain Java
 * and do not depend on this class or on any Spring type.
 */
@SpringBootApplication
public class ProspectorApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProspectorApplication.class, args);
    }
}
