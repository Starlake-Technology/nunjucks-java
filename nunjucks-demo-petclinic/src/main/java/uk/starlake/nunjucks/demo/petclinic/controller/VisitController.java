package uk.starlake.nunjucks.demo.petclinic.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import uk.starlake.nunjucks.demo.petclinic.model.Pet;
import uk.starlake.nunjucks.demo.petclinic.model.Visit;
import uk.starlake.nunjucks.demo.petclinic.service.ClinicService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Controller
@RequestMapping("/owners/{ownerId}/pets/{petId}/visits")
public class VisitController {

    private final ClinicService clinicService;

    public VisitController(ClinicService clinicService) {
        this.clinicService = clinicService;
    }

    @GetMapping("/new")
    public String initNewVisitForm(@PathVariable int ownerId, @PathVariable int petId, Model model) {
        Pet pet = clinicService.findPetById(petId);
        if (pet == null) {
            return "redirect:/owners/" + ownerId;
        }
        model.addAttribute("pet", pet);
        model.addAttribute("visit", new Visit());
        model.addAttribute("ownerId", ownerId);
        return "pets/createOrUpdateVisitForm";
    }

    @PostMapping("/new")
    public String processNewVisitForm(@PathVariable int ownerId, @PathVariable int petId,
                                       @RequestParam("date") String date,
                                       @RequestParam("description") String description) {
        Visit visit = new Visit();
        visit.setPetId(petId);
        visit.setDescription(description);
        try {
            visit.setDate(LocalDate.parse(date));
        } catch (DateTimeParseException e) {
            visit.setDate(LocalDate.now());
        }
        clinicService.saveVisit(visit);
        return "redirect:/owners/" + ownerId;
    }
}
