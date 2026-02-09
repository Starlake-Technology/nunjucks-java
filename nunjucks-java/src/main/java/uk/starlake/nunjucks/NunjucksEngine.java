package uk.starlake.nunjucks;

import uk.starlake.nunjucks.filter.BuiltinFilters;
import uk.starlake.nunjucks.filter.NunjucksFilter;
import uk.starlake.nunjucks.lexer.Lexer;
import uk.starlake.nunjucks.lexer.Token;
import uk.starlake.nunjucks.loader.ClasspathTemplateLoader;
import uk.starlake.nunjucks.loader.TemplateLoader;
import uk.starlake.nunjucks.parser.Parser;
import uk.starlake.nunjucks.parser.node.TemplateNode;
import uk.starlake.nunjucks.renderer.Renderer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class NunjucksEngine {

    private final TemplateLoader templateLoader;
    private final boolean autoescape;
    private final boolean trimBlocks;
    private final boolean lstripBlocks;
    private final boolean cacheTemplates;
    private final Map<String, NunjucksFilter> filters;
    private final Map<String, Object> globals;
    private final ConcurrentHashMap<String, TemplateNode> cache;
    private final Renderer renderer;

    private NunjucksEngine(Builder builder) {
        this.templateLoader = builder.templateLoader;
        this.autoescape = builder.autoescape;
        this.trimBlocks = builder.trimBlocks;
        this.lstripBlocks = builder.lstripBlocks;
        this.cacheTemplates = builder.cacheTemplates;
        this.filters = new ConcurrentHashMap<>(BuiltinFilters.getAll());
        if (builder.filters != null) {
            this.filters.putAll(builder.filters);
        }
        this.globals = new ConcurrentHashMap<>();
        if (builder.globals != null) {
            this.globals.putAll(builder.globals);
        }
        this.cache = new ConcurrentHashMap<>();
        this.renderer = new Renderer(filters, globals, autoescape, this::parseTemplate);
    }

    public String render(String templateName, Map<String, Object> model) {
        TemplateNode template = getTemplate(templateName);
        return renderer.render(template, model != null ? model : Map.of());
    }

    public String renderString(String templateString, Map<String, Object> model) {
        TemplateNode template = parseSource(templateString, "<string>");
        return renderer.render(template, model != null ? model : Map.of());
    }

    public TemplateNode getTemplate(String templateName) {
        if (cacheTemplates) {
            return cache.computeIfAbsent(templateName, this::parseTemplate);
        }
        return parseTemplate(templateName);
    }

    public void addFilter(String name, NunjucksFilter filter) {
        filters.put(name, filter);
    }

    public void addGlobal(String name, Object value) {
        globals.put(name, value);
    }

    public void clearCache() {
        cache.clear();
    }

    public TemplateLoader getTemplateLoader() {
        return templateLoader;
    }

    public boolean isAutoescape() {
        return autoescape;
    }

    public boolean isTrimBlocks() {
        return trimBlocks;
    }

    public boolean isLstripBlocks() {
        return lstripBlocks;
    }

    public boolean isCacheTemplates() {
        return cacheTemplates;
    }

    private TemplateNode parseTemplate(String templateName) {
        String source = templateLoader.load(templateName);
        return parseSource(source, templateName);
    }

    private TemplateNode parseSource(String source, String templateName) {
        Lexer lexer = new Lexer(source, templateName, trimBlocks, lstripBlocks);
        List<Token> tokens = lexer.tokenize();
        Parser parser = new Parser(tokens, templateName);
        return parser.parse();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private TemplateLoader templateLoader = new ClasspathTemplateLoader("/templates/");
        private boolean autoescape = true;
        private boolean trimBlocks = false;
        private boolean lstripBlocks = false;
        private boolean cacheTemplates = true;
        private Map<String, NunjucksFilter> filters;
        private Map<String, Object> globals;

        public Builder templateLoader(TemplateLoader templateLoader) {
            this.templateLoader = templateLoader;
            return this;
        }

        public Builder autoescape(boolean autoescape) {
            this.autoescape = autoescape;
            return this;
        }

        public Builder trimBlocks(boolean trimBlocks) {
            this.trimBlocks = trimBlocks;
            return this;
        }

        public Builder lstripBlocks(boolean lstripBlocks) {
            this.lstripBlocks = lstripBlocks;
            return this;
        }

        public Builder cacheTemplates(boolean cacheTemplates) {
            this.cacheTemplates = cacheTemplates;
            return this;
        }

        public Builder filter(String name, NunjucksFilter filter) {
            if (this.filters == null) this.filters = new HashMap<>();
            this.filters.put(name, filter);
            return this;
        }

        public Builder global(String name, Object value) {
            if (this.globals == null) this.globals = new HashMap<>();
            this.globals.put(name, value);
            return this;
        }

        public NunjucksEngine build() {
            return new NunjucksEngine(this);
        }
    }
}
