package uk.starlake.nunjucks.demo.petclinic.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import uk.starlake.nunjucks.demo.petclinic.model.Owner;
import uk.starlake.nunjucks.demo.petclinic.service.ClinicService;

import java.util.List;

@Controller
@RequestMapping("/owners")
public class OwnerController {

    private final ClinicService clinicService;

    public OwnerController(ClinicService clinicService) {
        this.clinicService = clinicService;
    }

    @GetMapping("/find")
    public String initFindForm(Model model) {
        model.addAttribute("owner", new Owner());
        return "owners/findOwners";
    }

    @GetMapping
    public String processFindForm(@RequestParam(value = "lastName", required = false) String lastName, Model model) {
        if (lastName == null || lastName.isBlank()) {
            lastName = "";
        }

        List<Owner> results = lastName.isEmpty()
                ? clinicService.findAllOwners()
                : clinicService.findOwnersByLastName(lastName);

        if (results.isEmpty()) {
            model.addAttribute("owner", new Owner());
            model.addAttribute("notFound", true);
            return "owners/findOwners";
        } else if (results.size() == 1) {
            return "redirect:/owners/" + results.get(0).getId();
        } else {
            model.addAttribute("owners", results);
            return "owners/ownersList";
        }
    }

    @GetMapping("/{ownerId}")
    public String showOwner(@PathVariable int ownerId, Model model) {
        Owner owner = clinicService.findOwnerById(ownerId);
        if (owner == null) {
            return "redirect:/owners/find";
        }
        model.addAttribute("owner", owner);
        return "owners/ownerDetails";
    }

    @GetMapping("/new")
    public String initCreationForm(Model model) {
        model.addAttribute("owner", new Owner());
        model.addAttribute("isNew", true);
        return "owners/createOrUpdateOwnerForm";
    }

    @PostMapping("/new")
    public String processCreationForm(@ModelAttribute Owner owner) {
        clinicService.saveOwner(owner);
        return "redirect:/owners/" + owner.getId();
    }

    @GetMapping("/{ownerId}/edit")
    public String initUpdateForm(@PathVariable int ownerId, Model model) {
        Owner owner = clinicService.findOwnerById(ownerId);
        if (owner == null) {
            return "redirect:/owners/find";
        }
        model.addAttribute("owner", owner);
        model.addAttribute("isNew", false);
        return "owners/createOrUpdateOwnerForm";
    }

    @PostMapping("/{ownerId}/edit")
    public String processUpdateForm(@PathVariable int ownerId, @ModelAttribute Owner owner) {
        owner.setId(ownerId);
        Owner existing = clinicService.findOwnerById(ownerId);
        if (existing != null) {
            owner.setPets(existing.getPets());
        }
        clinicService.saveOwner(owner);
        return "redirect:/owners/" + ownerId;
    }
}
