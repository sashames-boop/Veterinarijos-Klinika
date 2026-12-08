package main;

import hibernate.DatabaseConfig;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import models.User;
import security.Passwords;

import javax.swing.*;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.List;

/** Vienkartinis esamo administratoriaus slaptazodzio atkurimo irankis. */
public class PasswordReset {
    public static void main(String[] args) {
        JTextField usernameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JPasswordField confirmationField = new JPasswordField();
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 5));
        fields.add(new JLabel("Administratoriaus prisijungimo vardas:"));
        fields.add(usernameField);
        fields.add(new JLabel("Naujas slaptazodis:"));
        fields.add(passwordField);
        fields.add(new JLabel("Pakartokite slaptazodi:"));
        fields.add(confirmationField);

        int choice = JOptionPane.showConfirmDialog(null, fields,
                "Administratoriaus slaptazodzio atkurimas",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();
        char[] confirmation = confirmationField.getPassword();
        passwordField.setText("");
        confirmationField.setText("");
        try {
            if (username.isBlank()) {
                throw new IllegalArgumentException("Iveskite prisijungimo varda.");
            }
            if (!Arrays.equals(password, confirmation)) {
                throw new IllegalArgumentException("Slaptazodziai nesutampa.");
            }

            String passwordHash = Passwords.hash(new String(password));
            resetPassword(username, passwordHash);
            JOptionPane.showMessageDialog(null,
                    "Administratoriaus slaptazodis pakeistas. Dabar galite prisijungti.");
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(null, ex.getMessage(), "Klaida",
                    JOptionPane.ERROR_MESSAGE);
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(null,
                    "Nepavyko pakeisti slaptazodzio. Patikrinkite duomenu bazes rysi ir konsole.",
                    "Klaida", JOptionPane.ERROR_MESSAGE);
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
        }
    }

    private static void resetPassword(String username, String passwordHash) {
        try (EntityManagerFactory factory = Persistence.createEntityManagerFactory("Veterinarija", DatabaseConfig.getProperties())) {
            EntityManager em = factory.createEntityManager();
            try {
                em.getTransaction().begin();
                List<User> users = em.createQuery(
                                "SELECT u FROM User u WHERE u.username = :username",
                                User.class)
                        .setParameter("username", username)
                        .getResultList();

                if (users.size() != 1) {
                    throw new IllegalArgumentException(
                            "Vartotojas nerastas arba prisijungimo vardas nera unikalus."
                    );
                }

                users.getFirst().setPassword(passwordHash);
                em.getTransaction().commit();
            } catch (RuntimeException ex) {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                throw ex;
            } finally {
                em.close();
            }
        }
    }
}
