package com.tpsd.taskmanager.support;

import com.tpsd.taskmanager.common.error.ErrorResponseWriter;
import com.tpsd.taskmanager.config.CorsProperties;
import com.tpsd.taskmanager.config.JwtProperties;
import com.tpsd.taskmanager.security.JwtAuthenticationFilter;
import com.tpsd.taskmanager.security.JwtService;
import com.tpsd.taskmanager.security.RestAccessDeniedHandler;
import com.tpsd.taskmanager.security.RestAuthenticationEntryPoint;
import com.tpsd.taskmanager.security.SecurityConfig;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/**
 * Brings the real security configuration into {@code @WebMvcTest} slices, so controller tests exercise
 * the actual JWT filter, entry point and access rules instead of a mocked security layer.
 */
@TestConfiguration(proxyBeanMethods = false)
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class, ErrorResponseWriter.class})
public class WebSecurityTestConfig {

    @Bean
    Clock clock() {
        return TestClocks.FIXED;
    }

    /** Login is mocked at the service level in web-slice tests, so no user store is needed. */
    @Bean
    UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException(username);
        };
    }
}
