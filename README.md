# Nunjucks for Java

A **pure Java** implementation of the [Nunjucks](https://mozilla.github.io/nunjucks/) template engine with Spring Boot auto-configuration. No JavaScript runtime required.

## Modules

| Module | Description |
|---|---|
| `nunjucks-java` | Standalone Nunjucks engine — zero Spring dependencies |
| `spring-boot-starter-nunjucks` | Spring Boot starter with auto-configuration |

## Quick Start

### Standalone Usage (without Spring)

Add the `nunjucks-java` dependency:

```xml
<dependency>
    <groupId>uk.starlake</groupId>
    <artifactId>nunjucks-java</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

```java
NunjucksEngine engine = NunjucksEngine.builder()
        .templateLoader(new ClasspathTemplateLoader("/templates/"))
        .autoescape(true)
        .build();

String result = engine.render("hello.njk", Map.of("name", "World"));
// Or render inline:
String inline = engine.renderString("Hello, {{ name }}!", Map.of("name", "World"));
```

### Spring Boot Usage

Add the starter dependency:

```xml
<dependency>
    <groupId>uk.starlake</groupId>
    <artifactId>spring-boot-starter-nunjucks</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

Create templates in `src/main/resources/templates/` with `.njk` extension:

**`src/main/resources/templates/index.njk`**
```nunjucks
<html>
<body>
  <h1>{{ title }}</h1>
  {% if items %}
  <ul>
    {% for item in items %}
    <li>{{ item }}</li>
    {% endfor %}
  </ul>
  {% endif %}
</body>
</html>
```

**Controller:**
```java
@Controller
public class HomeController {

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("title", "Hello Nunjucks");
        model.addAttribute("items", List.of("Alpha", "Beta", "Gamma"));
        return "index";
    }
}
```

That's it! The auto-configuration handles everything.

## Configuration Properties

All properties are prefixed with `spring.nunjucks.*`:

| Property | Default | Description |
|---|---|---|
| `prefix` | `classpath:/templates/` | Template location prefix |
| `suffix` | `.njk` | Template file suffix |
| `cache` | `true` | Enable template caching |
| `charset` | `UTF-8` | Template encoding |
| `content-type` | `text/html` | Response content type |
| `autoescape` | `true` | HTML auto-escaping |
| `trim-blocks` | `false` | Trim newline after block tags |
| `lstrip-blocks` | `false` | Strip leading whitespace before block tags |

Example `application.properties`:
```properties
spring.nunjucks.autoescape=true
spring.nunjucks.suffix=.html
spring.nunjucks.cache=true
```

## Supported Features

### Tags
- `{{ expression }}` — output
- `{% if %}` / `{% elif %}` / `{% else %}` / `{% endif %}`
- `{% for item in list %}` / `{% else %}` / `{% endfor %}` — with full `loop` variable
- `{% set x = value %}` and `{% set x %}block{% endset %}`
- `{% extends "base.njk" %}` — template inheritance
- `{% block name %}` / `{% endblock %}` — with `{{ super() }}`
- `{% include "file.njk" %}` — with `ignore missing`
- `{% macro name(args) %}` / `{% endmacro %}`
- `{% call macroName() %}` / `{% endcall %}`
- `{% import "file.njk" as alias %}`
- `{% from "file.njk" import name %}`
- `{% filter name %}` / `{% endfilter %}`
- `{% raw %}` / `{% endraw %}`
- `{# comment #}`

### Expressions
- Literals: strings, numbers, booleans, `null`/`none`, arrays `[1, 2]`, objects `{a: 1}`
- Operators: `+`, `-`, `*`, `/`, `//`, `%`, `**`, `==`, `!=`, `<`, `>`, `<=`, `>=`
- Logical: `and`, `or`, `not`
- Membership: `in`, `not in`
- String concatenation: `~`
- Ternary: `value if condition else other`
- Member access: `obj.prop`, `obj["prop"]`
- Function calls: `func(arg1, arg2)`
- Filters: `value | filter`, `value | filter(arg)`

### Built-in Filters
**String:** `upper`, `lower`, `capitalize`, `title`, `trim`, `truncate`, `wordcount`, `replace`, `reverse`, `string`, `striptags`, `nl2br`, `urlize`, `wordwrap`, `center`, `ljust`, `rjust`, `indent`, `escape`/`e`, `safe`

**Number:** `abs`, `round`, `int`, `float`

**Collection:** `first`, `last`, `length`, `reverse`, `sort`, `dictsort`, `join`, `groupby`, `selectattr`, `rejectattr`, `map`, `list`, `unique`, `flatten`, `sum`, `min`, `max`, `batch`, `slice`, `select`, `reject`

**Other:** `default`/`d`, `dump`, `random`

### Built-in Global Functions
- `range(start?, stop, step?)`
- `cycler(item1, item2, ...)`
- `joiner(sep?)`

### Loop Variable
Inside `{% for %}` blocks, the `loop` variable provides:

| Property | Description |
|---|---|
| `loop.index` | 1-based index |
| `loop.index0` | 0-based index |
| `loop.first` | `true` if first iteration |
| `loop.last` | `true` if last iteration |
| `loop.length` | Total number of items |
| `loop.revindex` | Reverse 1-based index |
| `loop.revindex0` | Reverse 0-based index |

### Custom Filters

**Standalone:**
```java
engine.addFilter("shout", (value, args) -> String.valueOf(value).toUpperCase() + "!!!");
```

**Spring Boot:**
```java
@Bean
public NunjucksEngine nunjucksEngine() {
    NunjucksEngine engine = NunjucksEngine.builder()
            .templateLoader(new ClasspathTemplateLoader("/templates/"))
            .build();
    engine.addFilter("shout", (value, args) -> String.valueOf(value).toUpperCase() + "!!!");
    return engine;
}
```

## Template Syntax Comparison

| Feature | Nunjucks | Thymeleaf | Mustache |
|---|---|---|---|
| Variable | `{{ name }}` | `th:text="${name}"` | `{{name}}` |
| If | `{% if x %}...{% endif %}` | `th:if="${x}"` | `{{#x}}...{{/x}}` |
| For loop | `{% for i in list %}...{% endfor %}` | `th:each="i : ${list}"` | `{{#list}}...{{/list}}` |
| Inheritance | `{% extends "base.njk" %}` | `layout:decorate="base"` | N/A (partials only) |
| Include | `{% include "file.njk" %}` | `th:insert="file"` | `{{> file}}` |
| Filter | `{{ name \| upper }}` | N/A (use `#strings.toUpperCase()`) | N/A |
| Comment | `{# comment #}` | `<!-- /* comment */ -->` | `{{! comment }}` |
| Raw | `{% raw %}...{% endraw %}` | `th:inline="none"` | N/A |
| Set variable | `{% set x = 1 %}` | `th:with="x=1"` | N/A |
| Macro | `{% macro m() %}...{% endmacro %}` | `th:fragment="m"` | N/A |

## Template Loaders

The engine supports pluggable template loaders:

- `ClasspathTemplateLoader` — loads from classpath resources
- `FileSystemTemplateLoader` — loads from filesystem paths
- `StringTemplateLoader` — loads from programmatically registered strings
- `ChainedTemplateLoader` — tries multiple loaders in order

## Thread Safety

`NunjucksEngine` is fully thread-safe. Templates are parsed once and cached using `ConcurrentHashMap`. The engine can be safely shared across threads and used as a singleton.

## Requirements

- Java 17+
- Spring Boot 3.x (for the starter module only)
