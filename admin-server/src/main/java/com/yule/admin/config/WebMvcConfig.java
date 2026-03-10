package com.yule.admin.config;

import com.yule.admin.security.AppAuthInterceptor;
import com.yule.admin.security.AuthInterceptor;
import java.nio.file.Paths;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final AppAuthInterceptor appAuthInterceptor;

    public WebMvcConfig(AuthInterceptor authInterceptor, AppAuthInterceptor appAuthInterceptor) {
        this.authInterceptor = authInterceptor;
        this.appAuthInterceptor = appAuthInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor).addPathPatterns("/api/admin/**");
        registry.addInterceptor(appAuthInterceptor).addPathPatterns("/api/app/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
            .allowedOriginPatterns("*")
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(false);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
            .addResourceLocations(Paths.get(System.getProperty("user.dir"), "uploads").toUri().toString());
    }
}