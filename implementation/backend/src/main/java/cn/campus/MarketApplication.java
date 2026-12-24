package cn.campus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MarketApplication {
    public static void main(String[] args) {
        if ("worker".equals(System.getenv("NOTIFICATION_MODE"))) {
            new org.springframework.boot.builder.SpringApplicationBuilder(cn.notification.Worker.class)
                    .web(org.springframework.boot.WebApplicationType.NONE)
                    .run(args);
            return;
        }
        SpringApplication.run(MarketApplication.class, args);
    }
}
