package com.api.identity.unit.configuration;

import com.api.identity.shared.config.WebAppConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WebAppConfigTest {

    @TempDir
    private Path web;

    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws IOException {
        start(web.toString());
    }

    private void start(String path) throws IOException {
        Files.writeString(web.resolve("index.html"), "app");
        Files.writeString(web.resolve("config.js"), "config");
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.getEnvironment().getPropertySources()
                .addFirst(new MapPropertySource("test", Map.of("app.web.path", path)));
        context.register(Mvc.class, WebAppConfig.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void servesTheFilesOfTheWebFolder() throws Exception {
        mvc.perform(get("/config.js")).andExpect(content().string("config"));
        mvc.perform(get("/")).andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void answersFrontendRoutesWithTheIndex() throws Exception {
        mvc.perform(get("/workspaces")).andExpect(content().string("app"));
    }

    @Test
    void doesNotHideMissingFilesOrApiRoutes() throws Exception {
        mvc.perform(get("/assets/gone.js")).andExpect(status().isNotFound());
        mvc.perform(get("/v1/unknown")).andExpect(status().isNotFound());
    }

    @Test
    void aBlankPathDoesNotServeTheWorkingDirectory() throws Exception {
        context.close();
        start("");

        mvc.perform(get("/build.gradle")).andExpect(status().isNotFound());
    }

    @Configuration
    @EnableWebMvc
    static class Mvc {
    }
}
