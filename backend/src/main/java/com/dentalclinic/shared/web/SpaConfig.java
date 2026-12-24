package com.dentalclinic.shared.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.time.Duration;

/** Serves the bundled frontend and answers its client-side routes, at any depth, with index.html. */
@Configuration(proxyBeanMethods = false)
class SpaConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // The build puts a hash of the content into these names, so a file with a given name never changes.
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
        // Everything else is asked for again, which costs only a short "not modified" when nothing has changed.
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .setCacheControl(CacheControl.noCache())
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String path, Resource location) throws IOException {
                        Resource file = super.getResource(path, location);
                        if (file != null || isServerPath(path) || path.contains(".")) {
                            return file;
                        }
                        return super.getResource("index.html", location);
                    }
                });
    }

    private static boolean isServerPath(String path) {
        return path.startsWith("api/") || path.startsWith("actuator/");
    }
}
