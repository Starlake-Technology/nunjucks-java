package uk.starlake.nunjucks.loader;

import uk.starlake.nunjucks.exception.TemplateNotFoundException;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class FileSystemTemplateLoader implements TemplateLoader {

    private final Path baseDir;
    private final Charset charset;

    public FileSystemTemplateLoader(Path baseDir) {
        this(baseDir, StandardCharsets.UTF_8);
    }

    public FileSystemTemplateLoader(Path baseDir, Charset charset) {
        this.baseDir = baseDir;
        this.charset = charset;
    }

    @Override
    public String load(String name) throws TemplateNotFoundException {
        Path templatePath = baseDir.resolve(name);
        if (!Files.exists(templatePath)) {
            throw new TemplateNotFoundException(name);
        }
        try {
            return Files.readString(templatePath, charset);
        } catch (IOException e) {
            throw new TemplateNotFoundException(name);
        }
    }
}
