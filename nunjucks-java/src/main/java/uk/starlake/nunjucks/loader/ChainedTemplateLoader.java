package uk.starlake.nunjucks.loader;

import uk.starlake.nunjucks.exception.TemplateNotFoundException;

public class ChainedTemplateLoader implements TemplateLoader {

    private final TemplateLoader[] loaders;

    public ChainedTemplateLoader(TemplateLoader... loaders) {
        this.loaders = loaders;
    }

    @Override
    public String load(String name) throws TemplateNotFoundException {
        for (TemplateLoader loader : loaders) {
            try {
                return loader.load(name);
            } catch (TemplateNotFoundException e) {
                // Try next loader
            }
        }
        throw new TemplateNotFoundException(name);
    }
}
