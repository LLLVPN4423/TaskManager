package com.university.taskmanagement.config;

import com.university.taskmanagement.util.GoogleCalendarUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ThymeleafConfig {

    @Bean
    public GoogleCalendarUtil googleCalendarUtil() {
        return new GoogleCalendarUtil();
    }
}
