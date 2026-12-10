package ru.dryclean;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Точка входа в приложение «ИСС химчистки».
 */
@SpringBootApplication
public class DryCleanApplication {

    /** Запускает Spring Boot приложение. */
    public static void main(String[] args) {
        SpringApplication.run(DryCleanApplication.class, args);
    }
}
