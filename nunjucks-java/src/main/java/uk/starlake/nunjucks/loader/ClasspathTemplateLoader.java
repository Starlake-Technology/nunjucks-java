package uk.starlake.nunjucks.loader;

import uk.starlake.nunjucks.exception.TemplateNotFoundException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class ClasspathTemplateLoader implements TemplateLoader {

    private final String prefix;
    private final Charset charset;

    public ClasspathTemplateLoader(String prefix) {
        this(prefix, StandardCharsets.UTF_8);
    }

    public ClasspathTemplateLoader(String prefix, Charset charset) {
        this.prefix = prefix.endsWith("/") ? prefix : prefix + "/";
        this.charset = charset;
    }

    @Override
    public String load(String name) throws TemplateNotFoundException {
        String resourcePath = prefix + name;
        if (resourcePath.startsWith("classpath:")) {
            resourcePath = resourcePath.substring("classpath:".length());
        }
        if (!resourcePath.startsWith("/")) {
            resourcePath = "/" + resourcePath;
        }
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new TemplateNotFoundException(name);
            }
            return new String(is.readAllBytes(), charset);
        } catch (IOException e) {
            throw new TemplateNotFoundException(name);
        }
    }
}
