package uk.starlake.nunjucks.demo.petclinic.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Pet {

    private int id;
    private String name;
    private LocalDate birthDate;
    private PetType type;
    private int ownerId;
    private List<Visit> visits = new ArrayList<>();

    public Pet() {}

    public Pet(int id, String name, LocalDate birthDate, PetType type, int ownerId) {
        this.id = id;
        this.name = name;
        this.birthDate = birthDate;
        this.type = type;
        this.ownerId = ownerId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }

    public PetType getType() { return type; }
    public void setType(PetType type) { this.type = type; }

    public int getOwnerId() { return ownerId; }
    public void setOwnerId(int ownerId) { this.ownerId = ownerId; }

    public List<Visit> getVisits() { return visits; }
    public void setVisits(List<Visit> visits) { this.visits = visits; }

    public void addVisit(Visit visit) {
        visits.add(visit);
    }
}
