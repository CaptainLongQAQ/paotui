package com.yule.admin.config;

import com.yule.admin.store.InMemoryDataStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DemoDataConfig {

    @Bean
    public CommandLineRunner demoDataRunner(InMemoryDataStore store) {
        return args -> store.seedDemoDataIfNeeded();
    }
}
