package models;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "care_service")
public class CareService {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(nullable = false)
    private String name;
    @Column(length = 2000)
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ServiceType type;
    @Enumerated(EnumType.STRING)
    private ServiceLocation location;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;
    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;
    @Column(nullable = false)
    private boolean active = true;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @ElementCollection
    @CollectionTable(name = "care_service_pet_types", joinColumns = @JoinColumn(name = "service_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "pet_type", nullable = false)
    private List<PetType> petTypes = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "care_service_pet_sizes", joinColumns = @JoinColumn(name = "service_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "pet_size", nullable = false)
    private List<PetSize> petSizes = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "care_service_employees", joinColumns = @JoinColumn(name = "service_id"), inverseJoinColumns = @JoinColumn(name = "employee_id"))
    private List<User> employees = new ArrayList<>();

    public CareService() {}

    public CareService(String name, String description, ServiceType type, BigDecimal price, int durationMinutes, Company company) {
        this.name = name;
        this.description = description;
        this.type = type;
        this.price = price;
        this.durationMinutes = durationMinutes;
        this.company = company;
    }

    // Getteriai ir Setteriai
    public Integer getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public ServiceType getType() { return type; }
    public void setType(ServiceType type) { this.type = type; }

    public ServiceLocation getLocation() { return location == null ? ServiceLocation.AT_COMPANY : location; }
    public void setLocation(ServiceLocation location) { this.location = location; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }

    public List<PetType> getPetTypes() { return petTypes; }

    public List<PetSize> getPetSizes() { return petSizes; }

    public List<User> getEmployees() { return employees; }

    @Override
    public String toString() {
        return name;
    }
}
