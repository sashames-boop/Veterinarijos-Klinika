package models;

import jakarta.persistence.Entity;

@Entity
public class Manager extends User {

    public Manager() {
    }

    public Manager(String name, String phone, String username, String password) {
        super(name, phone, username, password);
    }

    @Override
    public String toString() {
        return "Manager " + getName();
    }
}