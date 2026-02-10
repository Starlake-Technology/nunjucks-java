package uk.starlake.nunjucks.demo.petclinic.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import uk.starlake.nunjucks.demo.petclinic.model.Owner;
import uk.starlake.nunjucks.demo.petclinic.model.Pet;
import uk.starlake.nunjucks.demo.petclinic.model.PetType;
import uk.starlake.nunjucks.demo.petclinic.service.ClinicService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@Controller
@RequestMapping("/owners/{ownerId}/pets")
public class PetController {

    private final ClinicService clinicService;

    public PetController(ClinicService clinicService) {
        this.clinicService = clinicService;
    }

    @GetMapping("/new")
    public String initCreationForm(@PathVariable int ownerId, Model model) {
        Owner owner = clinicService.findOwnerById(ownerId);
        if (owner == null) {
            return "redirect:/owners/find";
        }
        model.addAttribute("owner", owner);
        model.addAttribute("pet", new Pet());
        model.addAttribute("types", clinicService.findPetTypes());
        model.addAttribute("isNew", true);
        return "pets/createOrUpdatePetForm";
    }

    @PostMapping("/new")
    public String processCreationForm(@PathVariable int ownerId,
                                       @RequestParam("name") String name,
                                       @RequestParam("birthDate") String birthDate,
                                       @RequestParam("typeId") int typeId) {
        PetType type = clinicService.findPetTypeById(typeId);
        Pet pet = new Pet();
        pet.setName(name);
        pet.setBirthDate(parseDate(birthDate));
        pet.setType(type);
        pet.setOwnerId(ownerId);
        clinicService.savePet(pet);
        return "redirect:/owners/" + ownerId;
    }

    @GetMapping("/{petId}/edit")
    public String initUpdateForm(@PathVariable int ownerId, @PathVariable int petId, Model model) {
        Owner owner = clinicService.findOwnerById(ownerId);
        Pet pet = clinicService.findPetById(petId);
        if (owner == null || pet == null) {
            return "redirect:/owners/find";
        }
        model.addAttribute("owner", owner);
        model.addAttribute("pet", pet);
        model.addAttribute("types", clinicService.findPetTypes());
        model.addAttribute("isNew", false);
        return "pets/createOrUpdatePetForm";
    }

    @PostMapping("/{petId}/edit")
    public String processUpdateForm(@PathVariable int ownerId, @PathVariable int petId,
                                     @RequestParam("name") String name,
                                     @RequestParam("birthDate") String birthDate,
                                     @RequestParam("typeId") int typeId) {
        Pet pet = clinicService.findPetById(petId);
        if (pet != null) {
            PetType type = clinicService.findPetTypeById(typeId);
            pet.setName(name);
            pet.setBirthDate(parseDate(birthDate));
            pet.setType(type);
            clinicService.savePet(pet);
        }
        return "redirect:/owners/" + ownerId;
    }

    private LocalDate parseDate(String date) {
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            return LocalDate.now();
        }
    }
}
