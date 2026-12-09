package models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Registration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String date;
    private String time;
    @ManyToOne
    private Client client;
    @ManyToOne
    private Pet pet;
    @ManyToOne
    private Vet vet;
    @ManyToOne
    private Groomer groomer;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id")
    private CareService service;
    @Enumerated(EnumType.STRING)
    @Column(name = "pet_size")
    private PetSize petSize;
    @Enumerated(EnumType.STRING)
    private RegistrationStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    @Column(length = 4000)
    private String actions;
    private Double distanceKm;
    private Boolean fed;
    private boolean confirmed;
    private Boolean cancelled = false;

    public boolean isCancelled() { return Boolean.TRUE.equals(cancelled); }

    public Registration() {}
    public Registration(String date, String time, Client client, Pet pet, Vet vet) {
        this.date = date;
        this.time = time;
        this.client = client;
        this.pet = pet;
        this.vet = vet;
        this.confirmed = false;

        client.getRegistrations().add(this);
        pet.getRegistrations().add(this);
        vet.getRegistrations().add(this);
    }
    public Registration(String date, String time, Client client, Pet pet, Groomer groomer) {
        this.date = date;
        this.time = time;
        this.client = client;
        this.pet = pet;
        this.groomer = groomer;
        this.confirmed = false;

        client.getRegistrations().add(this);
        pet.getRegistrations().add(this);
        groomer.getRegistrations().add(this);
    }

    public RegistrationStatus getStatus() {
        return status != null ? status : isCancelled() ? RegistrationStatus.CANCELLED
                : confirmed ? RegistrationStatus.CONFIRMED : RegistrationStatus.PENDING;
    }

    public void confirm() {
        if (getStatus() != RegistrationStatus.PENDING && getStatus() != RegistrationStatus.CONFIRMED)
            throw new IllegalStateException("Only pending registrations can be confirmed.");
        confirmed = true;
        status = RegistrationStatus.CONFIRMED;
    }

    public void cancel() {
        if (getStatus() == RegistrationStatus.IN_PROGRESS || getStatus() == RegistrationStatus.COMPLETED)
            throw new IllegalStateException("Started or completed registrations cannot be cancelled.");
        cancelled = true;
        confirmed = false;
        status = RegistrationStatus.CANCELLED;
    }

    public void startExecution() {
        if (getStatus() != RegistrationStatus.CONFIRMED) throw new IllegalStateException("Confirm the registration first.");
        startedAt = LocalDateTime.now();
        status = RegistrationStatus.IN_PROGRESS;
    }

    public void finishExecution() {
        if (getStatus() != RegistrationStatus.IN_PROGRESS) throw new IllegalStateException("Start the service first.");
        finishedAt = LocalDateTime.now();
        status = RegistrationStatus.COMPLETED;
    }



    // Getteriai ir Setteriai
    public Integer getId() {return id;}

    public String getDate() {
        return date;
    }
    public void setDate(String date) {
        this.date = date;
    }

    public String getTime() {
        return time;
    }
    public void setTime(String time) {
        this.time = time;
    }

    public Client getClient() { return client; }

    public Pet getPet() {
        return pet;
    }

    public Vet getVet() {
        return vet;
    }

    public Groomer getGroomer() { return groomer; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }

    public String getActions() { return actions; }
    public void setActions(String actions) { this.actions = actions; }

    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }

    public Boolean getFed() { return fed; }
    public void setFed(Boolean fed) { this.fed = fed; }

    public CareService getService() { return service; }
    public void setService(CareService service) { this.service = service; }

    public PetSize getPetSize() { return petSize; }
    public void setPetSize(PetSize petSize) { this.petSize = petSize; }

    public boolean isConfirmed() {
        return getStatus() == RegistrationStatus.CONFIRMED;
    }

    @Override
    public String toString() {
        String specialist = vet != null ? vet.toString() : groomer != null ? groomer.toString() : "Unassigned";
        return date + " " + time + " | " + specialist + " | "
                + getStatus().name().toLowerCase(java.util.Locale.ROOT);
    }
}