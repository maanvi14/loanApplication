package com.example.loanapplication.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.time.Duration;

/*
 * CONFIGURATION CLASS:
 *
 * Defines the RestClient bean used by loan-application to communicate with the separate user-service application.
 */
@Configuration //tells Spring that this class contains configuration.
public class UserServiceClientConfig {

    /*
     * Creates a RestClient configured with the base URL of the User Service.
     *
     * Other classes can use this bean to send HTTP requests to user-service.
     */
    @Bean //tells Spring to create and manage the returned object.
    public RestClient userServiceRestClient(@Value("${user-service.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(3));
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}
