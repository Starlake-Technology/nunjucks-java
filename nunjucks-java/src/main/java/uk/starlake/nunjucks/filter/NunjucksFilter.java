package uk.starlake.nunjucks.filter;

import java.util.List;

@FunctionalInterface
public interface NunjucksFilter {
    Object apply(Object value, List<Object> args);
}
