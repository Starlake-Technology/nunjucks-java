package uk.starlake.nunjucks.demo.petclinic.model;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class Vet {

    private int id;
    private String firstName;
    private String lastName;
    private List<Specialty> specialties = new ArrayList<>();

    public Vet() {}

    public Vet(int id, String firstName, String lastName, List<Specialty> specialties) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.specialties = specialties != null ? specialties : new ArrayList<>();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public List<Specialty> getSpecialties() { return specialties; }
    public void setSpecialties(List<Specialty> specialties) { this.specialties = specialties; }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public String getSpecialtiesAsString() {
        if (specialties.isEmpty()) return "none";
        return specialties.stream().map(Specialty::getName).collect(Collectors.joining(", "));
    }
}
