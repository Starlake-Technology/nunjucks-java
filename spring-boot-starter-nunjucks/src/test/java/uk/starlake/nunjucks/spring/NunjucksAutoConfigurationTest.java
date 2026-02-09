package uk.starlake.nunjucks.spring;

import uk.starlake.nunjucks.NunjucksEngine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class NunjucksAutoConfigurationTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
        assertNotNull(context);
    }

    @Test
    void nunjucksEngineBeanCreated() {
        NunjucksEngine engine = context.getBean(NunjucksEngine.class);
        assertNotNull(engine);
    }

    @Test
    void viewResolverBeanCreated() {
        NunjucksViewResolver resolver = context.getBean(NunjucksViewResolver.class);
        assertNotNull(resolver);
    }

    @Test
    void renderSimpleTemplate() throws Exception {
        mockMvc.perform(get("/index"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<h1>Hello Nunjucks</h1>")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<li>Alpha</li>")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<li>Beta</li>")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<li>Gamma</li>")));
    }

    @Test
    void renderTemplateInheritance() throws Exception {
        mockMvc.perform(get("/page"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<title>My Page</title>")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<p>Welcome!</p>")));
    }

    @Test
    void renderTemplateInclude() throws Exception {
        mockMvc.perform(get("/include"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<span>Included: hello</span>")));
    }

    @SpringBootApplication
    static class TestApplication {
    }
}
