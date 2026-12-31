package com.api.identity.shared.config;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.nio.file.Path;
import java.util.regex.Pattern;

@Configuration
public class WebAppConfig implements WebMvcConfigurer {

    private static final Pattern NOT_A_FRONTEND_ROUTE = Pattern.compile("(v1|v3|actuator|docs|swagger-ui)(/.*)?|.*\\.[^/]*");

    private final String location;

    @Autowired
    public WebAppConfig(Environment environment) {
        var configured = environment.getProperty("app.web.path", "");
        var path = Path.of(StringUtils.defaultIfBlank(configured, "/app/web")).toUri().toString();
        this.location = Strings.CS.appendIfMissing(path, "/");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations(location)
                .resourceChain(false)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(@NonNull String resourcePath, @NonNull Resource folder) throws IOException {
                        var found = super.getResource(resourcePath, folder);
                        if (found != null || NOT_A_FRONTEND_ROUTE.matcher(resourcePath).matches()) {
                            return found;
                        }
                        return super.getResource("index.html", folder);
                    }
                });
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }
}
