package uk.starlake.nunjucks.demo.petclinic.service;

import org.springframework.stereotype.Service;
import uk.starlake.nunjucks.demo.petclinic.model.*;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
public class ClinicService {

    private final Map<Integer, Owner> owners = new ConcurrentHashMap<>();
    private final Map<Integer, Pet> pets = new ConcurrentHashMap<>();
    private final Map<Integer, Visit> visits = new ConcurrentHashMap<>();
    private final Map<Integer, Vet> vets = new ConcurrentHashMap<>();
    private final List<PetType> petTypes = new ArrayList<>();
    private final List<Specialty> specialties = new ArrayList<>();

    private final AtomicInteger ownerIdGen = new AtomicInteger(10);
    private final AtomicInteger petIdGen = new AtomicInteger(20);
    private final AtomicInteger visitIdGen = new AtomicInteger(10);

    public ClinicService() {
        initData();
    }

    private void initData() {
        // Pet types
        petTypes.addAll(List.of(
                new PetType(1, "cat"),
                new PetType(2, "dog"),
                new PetType(3, "lizard"),
                new PetType(4, "snake"),
                new PetType(5, "bird"),
                new PetType(6, "hamster")
        ));

        // Specialties
        specialties.addAll(List.of(
                new Specialty(1, "radiology"),
                new Specialty(2, "surgery"),
                new Specialty(3, "dentistry")
        ));

        // Vets
        vets.put(1, new Vet(1, "James", "Carter", List.of()));
        vets.put(2, new Vet(2, "Helen", "Leary", List.of(specialties.get(0))));
        vets.put(3, new Vet(3, "Linda", "Douglas", List.of(specialties.get(1), specialties.get(2))));
        vets.put(4, new Vet(4, "Rafael", "Ortega", List.of(specialties.get(1))));
        vets.put(5, new Vet(5, "Henry", "Stevens", List.of(specialties.get(0))));
        vets.put(6, new Vet(6, "Sharon", "Jenkins", List.of()));

        // Owners
        Owner george = new Owner(1, "George", "Franklin", "110 W. Liberty St.", "Madison", "6085551023");
        Owner betty = new Owner(2, "Betty", "Davis", "638 Cardinal Ave.", "Sun Prairie", "6085551749");
        Owner eduardo = new Owner(3, "Eduardo", "Rodriquez", "2693 Commerce St.", "McFarland", "6085558763");
        Owner harold = new Owner(4, "Harold", "Davis", "563 Friendly St.", "Windsor", "6085553198");
        Owner peter = new Owner(5, "Peter", "McTavish", "2387 S. Fair Way", "Madison", "6085552765");
        Owner jean = new Owner(6, "Jean", "Coleman", "105 N. Lake St.", "Monona", "6085552654");
        Owner jeff = new Owner(7, "Jeff", "Black", "1450 Oak Blvd.", "Monona", "6085555387");
        Owner maria = new Owner(8, "Maria", "Escobito", "345 Maple St.", "Madison", "6085557683");
        Owner david = new Owner(9, "David", "Schroeder", "2749 Blackhawk Trail", "Madison", "6085559435");
        Owner carlos = new Owner(10, "Carlos", "Estaban", "2335 Independence La.", "Waunakee", "6085555487");

        for (Owner o : List.of(george, betty, eduardo, harold, peter, jean, jeff, maria, david, carlos)) {
            owners.put(o.getId(), o);
        }

        // Pets
        addPetToOwner(new Pet(1, "Leo", LocalDate.of(2020, 9, 7), petTypes.get(0), 1), george);
        addPetToOwner(new Pet(2, "Basil", LocalDate.of(2022, 8, 6), petTypes.get(5), 2), betty);
        addPetToOwner(new Pet(3, "Rosy", LocalDate.of(2021, 4, 17), petTypes.get(1), 3), eduardo);
        addPetToOwner(new Pet(4, "Jewel", LocalDate.of(2020, 3, 7), petTypes.get(1), 3), eduardo);
        addPetToOwner(new Pet(5, "Iggy", LocalDate.of(2020, 11, 30), petTypes.get(2), 4), harold);
        addPetToOwner(new Pet(6, "George", LocalDate.of(2020, 1, 20), petTypes.get(3), 5), peter);
        addPetToOwner(new Pet(7, "Samantha", LocalDate.of(2022, 9, 4), petTypes.get(0), 6), jean);
        addPetToOwner(new Pet(8, "Max", LocalDate.of(2022, 9, 4), petTypes.get(0), 6), jean);
        addPetToOwner(new Pet(9, "Lucky", LocalDate.of(2021, 8, 6), petTypes.get(4), 7), jeff);
        addPetToOwner(new Pet(10, "Mulligan", LocalDate.of(2017, 2, 24), petTypes.get(1), 8), maria);
        addPetToOwner(new Pet(11, "Freddy", LocalDate.of(2020, 3, 9), petTypes.get(4), 9), david);
        addPetToOwner(new Pet(12, "Lucky", LocalDate.of(2020, 6, 24), petTypes.get(1), 10), carlos);
        addPetToOwner(new Pet(13, "Sly", LocalDate.of(2022, 6, 8), petTypes.get(0), 10), carlos);

        // Visits
        Visit v1 = new Visit(1, LocalDate.of(2023, 1, 1), "rabies shot", 7);
        Visit v2 = new Visit(2, LocalDate.of(2023, 3, 4), "rabies shot", 8);
        Visit v3 = new Visit(3, LocalDate.of(2023, 6, 4), "neutered", 8);
        Visit v4 = new Visit(4, LocalDate.of(2023, 9, 4), "spayed", 7);
        visits.put(v1.getId(), v1);
        visits.put(v2.getId(), v2);
        visits.put(v3.getId(), v3);
        visits.put(v4.getId(), v4);
        pets.get(7).getVisits().addAll(List.of(v1, v4));
        pets.get(8).getVisits().addAll(List.of(v2, v3));
    }

    private void addPetToOwner(Pet pet, Owner owner) {
        pets.put(pet.getId(), pet);
        owner.getPets().add(pet);
    }

    // Owners
    public List<Owner> findAllOwners() {
        return new ArrayList<>(owners.values()).stream()
                .sorted(Comparator.comparing(Owner::getLastName))
                .collect(Collectors.toList());
    }

    public List<Owner> findOwnersByLastName(String lastName) {
        return owners.values().stream()
                .filter(o -> o.getLastName().toLowerCase().contains(lastName.toLowerCase()))
                .sorted(Comparator.comparing(Owner::getLastName))
                .collect(Collectors.toList());
    }

    public Owner findOwnerById(int id) {
        return owners.get(id);
    }

    public Owner saveOwner(Owner owner) {
        if (owner.getId() == 0) {
            owner.setId(ownerIdGen.incrementAndGet());
        }
        owners.put(owner.getId(), owner);
        return owner;
    }

    // Pets
    public Pet findPetById(int id) {
        return pets.get(id);
    }

    public Pet savePet(Pet pet) {
        if (pet.getId() == 0) {
            pet.setId(petIdGen.incrementAndGet());
        }
        pets.put(pet.getId(), pet);
        Owner owner = owners.get(pet.getOwnerId());
        if (owner != null && owner.getPets().stream().noneMatch(p -> p.getId() == pet.getId())) {
            owner.getPets().add(pet);
        }
        return pet;
    }

    // Visits
    public Visit saveVisit(Visit visit) {
        if (visit.getId() == 0) {
            visit.setId(visitIdGen.incrementAndGet());
        }
        visits.put(visit.getId(), visit);
        Pet pet = pets.get(visit.getPetId());
        if (pet != null) {
            pet.getVisits().add(visit);
        }
        return visit;
    }

    // Vets
    public List<Vet> findAllVets() {
        return new ArrayList<>(vets.values()).stream()
                .sorted(Comparator.comparing(Vet::getLastName))
                .collect(Collectors.toList());
    }

    // Pet types
    public List<PetType> findPetTypes() {
        return Collections.unmodifiableList(petTypes);
    }

    public PetType findPetTypeById(int id) {
        return petTypes.stream().filter(t -> t.getId() == id).findFirst().orElse(null);
    }
}
