package com.telious.worksphere;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Application entry point.
 *
 * <p>{@code @SpringBootApplication} is a convenience annotation that bundles:
 * <ul>
 *   <li>{@code @Configuration} - this class can define beans,</li>
 *   <li>{@code @EnableAutoConfiguration} - Spring Boot wires up Tomcat, JPA,
 *       Security, etc. based on the libraries on the classpath,</li>
 *   <li>{@code @ComponentScan} - scans this package and sub-packages for
 *       {@code @Component}, {@code @Service}, {@code @Repository},
 *       {@code @Controller} / {@code @RestController} beans.</li>
 * </ul>
 *
 * <p>Running {@code main} starts an embedded web server. There is no external
 * Tomcat to install - this is the standard Spring Boot model.
 */
@SpringBootApplication
public class WorkSphereApplication {

    public static void main(String[] args) {
        SpringApplication.run(WorkSphereApplication.class, args);
    }
}
