package uk.starlake.nunjucks.demo.petclinic.model;

import java.time.LocalDate;

public class Visit {

    private int id;
    private LocalDate date;
    private String description;
    private int petId;

    public Visit() {
        this.date = LocalDate.now();
    }

    public Visit(int id, LocalDate date, String description, int petId) {
        this.id = id;
        this.date = date;
        this.description = description;
        this.petId = petId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getPetId() { return petId; }
    public void setPetId(int petId) { this.petId = petId; }
}
