package uk.starlake.nunjucks.spring;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class TestController {

    @GetMapping("/index")
    public String index(Model model) {
        model.addAttribute("title", "Hello Nunjucks");
        model.addAttribute("showItems", true);
        model.addAttribute("items", List.of("Alpha", "Beta", "Gamma"));
        return "index";
    }

    @GetMapping("/page")
    public String page(Model model) {
        model.addAttribute("pageTitle", "My Page");
        model.addAttribute("message", "Welcome!");
        return "page";
    }

    @GetMapping("/include")
    public String include(Model model) {
        model.addAttribute("text", "hello");
        return "include_test";
    }
}
