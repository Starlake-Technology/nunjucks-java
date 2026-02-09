package uk.starlake.nunjucks.loader;

import uk.starlake.nunjucks.exception.TemplateNotFoundException;

import java.util.concurrent.ConcurrentHashMap;

public class StringTemplateLoader implements TemplateLoader {

    private final ConcurrentHashMap<String, String> templates = new ConcurrentHashMap<>();

    public void put(String name, String content) {
        templates.put(name, content);
    }

    public void remove(String name) {
        templates.remove(name);
    }

    @Override
    public String load(String name) throws TemplateNotFoundException {
        String content = templates.get(name);
        if (content == null) {
            throw new TemplateNotFoundException(name);
        }
        return content;
    }
}
