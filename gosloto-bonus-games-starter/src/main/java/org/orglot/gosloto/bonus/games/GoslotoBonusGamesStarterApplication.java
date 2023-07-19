package org.orglot.gosloto.bonus.games;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;

@SpringBootApplication(exclude = SecurityAutoConfiguration.class)
public class GoslotoBonusGamesStarterApplication {
    public static void main(String[] args) {
        SpringApplication.run(GoslotoBonusGamesStarterApplication.class, args);
    }

}
