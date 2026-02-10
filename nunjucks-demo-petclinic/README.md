# Nunjucks PetClinic Demo

A Spring Boot demo application based on the [Spring PetClinic](https://github.com/spring-projects/spring-petclinic), using **Nunjucks templates** rendered by the pure Java [nunjucks-java](../nunjucks-java) engine.

## Running the Application

```bash
# From the project root
mvn package -pl nunjucks-demo-petclinic -am -DskipTests
java -jar nunjucks-demo-petclinic/target/nunjucks-demo-petclinic-1.0.0-SNAPSHOT.jar
```

Then open [http://localhost:8080](http://localhost:8080) in your browser.

## Pages

| URL | Description |
|---|---|
| `/` | Welcome page |
| `/owners/find` | Find owners by last name |
| `/owners` | List all owners (blank search) |
| `/owners/{id}` | Owner details with pets and visits |
| `/owners/new` | Add a new owner |
| `/owners/{id}/edit` | Edit an owner |
| `/owners/{id}/pets/new` | Add a new pet |
| `/owners/{id}/pets/{petId}/edit` | Edit a pet |
| `/owners/{id}/pets/{petId}/visits/new` | Add a visit |
| `/vets` | List veterinarians |
| `/oups` | Trigger an error (error page demo) |

## Nunjucks Features Demonstrated

This demo showcases the following Nunjucks template features:

- **Template inheritance** — `{% extends "layout.njk" %}` with `{% block %}` overrides
- **Includes** — `{% include %}` for partial templates
- **Macros** — `{% macro inputField(...) %}` for reusable form fields, imported via `{% import "fragments/formMacros.njk" as form %}`
- **Loops** — `{% for pet in owner.pets %}` with `loop.last` access
- **Conditionals** — `{% if %}` / `{% elif %}` / `{% else %}` for dynamic content
- **Filters** — `capitalize`, `default`, `length` used throughout templates
- **Ternary expressions** — `"s" if count != 1 else ""`
- **Nested property access** — `pet.type.name`, `owner.firstName`

## Configuration

The application uses these Nunjucks properties in `application.properties`:

```properties
spring.nunjucks.prefix=classpath:/templates/
spring.nunjucks.suffix=.njk
spring.nunjucks.cache=false
spring.nunjucks.autoescape=false
```

## Project Structure

```
src/main/java/.../petclinic/
├── PetClinicApplication.java          # Spring Boot main class
├── controller/
│   ├── WelcomeController.java         # Home page
│   ├── OwnerController.java           # Owner CRUD
│   ├── PetController.java             # Pet CRUD
│   ├── VisitController.java           # Visit creation
│   ├── VetController.java             # Vet listing
│   └── CrashController.java           # Error demo
├── model/
│   ├── Owner.java, Pet.java, PetType.java
│   ├── Vet.java, Specialty.java, Visit.java
└── service/
    └── ClinicService.java             # In-memory data store

src/main/resources/
├── application.properties
├── static/css/petclinic.css
└── templates/
    ├── layout.njk                     # Base layout with nav and footer
    ├── welcome.njk                    # Home page
    ├── error.njk                      # Error page
    ├── fragments/
    │   └── formMacros.njk             # Reusable form macros
    ├── owners/
    │   ├── findOwners.njk
    │   ├── ownersList.njk
    │   ├── ownerDetails.njk
    │   └── createOrUpdateOwnerForm.njk
    ├── pets/
    │   ├── createOrUpdatePetForm.njk
    │   └── createOrUpdateVisitForm.njk
    └── vets/
        └── vetList.njk
```
