package models;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String name;
    private String city;
    private String address;
    private Double latitude;
    private Double longitude;

    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "manager_id", nullable = false)
    private Manager manager;

    public Company() {}

    public Company(String name, String city, String address, Manager manager) {
        this.name = name;
        this.city = city;
        this.address = address;
        this.manager = manager;
    }

    public Integer getId() {return id;}

    public String getName() {return name;}
    public void setName(String name) {this.name = name;}

    public String getCity() {return city;}
    public void setCity(String city) {this.city = city;}

    public String getAddress() {return address;}
    public void setAddress(String address) {this.address = address;}

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public boolean isActive() {return active;}
    public void setActive(boolean active) {this.active = active;}

    public Manager getManager() {return manager;}
    public void setManager(Manager manager) {this.manager = manager;}

    @Override
    public String toString() {
        return name + " (" + city + ")";
    }
}