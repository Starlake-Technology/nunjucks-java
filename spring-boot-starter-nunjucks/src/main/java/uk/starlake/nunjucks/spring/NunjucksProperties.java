package uk.starlake.nunjucks.spring;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.nunjucks")
public class NunjucksProperties {

    private String prefix = "classpath:/templates/";
    private String suffix = ".njk";
    private boolean cache = true;
    private String charset = "UTF-8";
    private String contentType = "text/html";
    private boolean autoescape = true;
    private boolean trimBlocks = false;
    private boolean lstripBlocks = false;
    private boolean checkTemplateLocation = true;

    public String getPrefix() {
        return prefix;
    }

    public void setPrefix(String prefix) {
        this.prefix = prefix;
    }

    public String getSuffix() {
        return suffix;
    }

    public void setSuffix(String suffix) {
        this.suffix = suffix;
    }

    public boolean isCache() {
        return cache;
    }

    public void setCache(boolean cache) {
        this.cache = cache;
    }

    public String getCharset() {
        return charset;
    }

    public void setCharset(String charset) {
        this.charset = charset;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public boolean isAutoescape() {
        return autoescape;
    }

    public void setAutoescape(boolean autoescape) {
        this.autoescape = autoescape;
    }

    public boolean isTrimBlocks() {
        return trimBlocks;
    }

    public void setTrimBlocks(boolean trimBlocks) {
        this.trimBlocks = trimBlocks;
    }

    public boolean isLstripBlocks() {
        return lstripBlocks;
    }

    public void setLstripBlocks(boolean lstripBlocks) {
        this.lstripBlocks = lstripBlocks;
    }

    public boolean isCheckTemplateLocation() {
        return checkTemplateLocation;
    }

    public void setCheckTemplateLocation(boolean checkTemplateLocation) {
        this.checkTemplateLocation = checkTemplateLocation;
    }
}
