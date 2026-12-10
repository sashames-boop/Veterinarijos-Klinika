package hibernate;


import jakarta.persistence.*;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import models.*;
import org.hibernate.Hibernate;
import security.Passwords;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import static main.MainApp.entityManagerFactory;

public class CustomHibernate extends GenericHibernate {
    public CustomHibernate(EntityManagerFactory entityManagerFactory) {
        super(entityManagerFactory);
    }

    public User getUserByCredentials(String login, String password) {
        User user = getUserByUsername(login);
        if (user == null || user.isBlocked()) {
            return null;
        }
        return Passwords.matches(password, user.getPassword()) ? user : null;
    }


    public static User getUserByUsername(String username) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        try {
            CriteriaBuilder cb = entityManager.getCriteriaBuilder();
            CriteriaQuery<User> query = cb.createQuery(User.class);
            Root<User> root = query.from(User.class);

            query.select(root).where(
                    cb.equal(root.get("username"), username)
            );
            TypedQuery<User> q = entityManager.createQuery(query);
            return q.getSingleResult();
        } catch (NoResultException e) {
            return null;
        } finally {
            if (entityManager != null) entityManager.close();
        }
    }

    public static LoginStatus validateLogin(String username, String password) {
        User currentUser = getUserByUsername(username);
        if (currentUser == null) {
            return LoginStatus.USER_NOT_FOUND;
        }
        if (!Passwords.matches(password, currentUser.getPassword())) {
            return LoginStatus.WRONG_PASSWORD;
        }
        if (currentUser.isBlocked()) {
            return LoginStatus.BLOCKED;
        }
        return LoginStatus.SUCCESS;
    }

    public static void assignPet(Integer clientId, Integer petId) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        try {
            entityManager.getTransaction().begin();
            Client client = entityManager.find(Client.class, clientId);
            Pet pet = entityManager.find(Pet.class, petId);

            if(client == null || pet == null) {
                throw new IllegalArgumentException("Client or pet does not exist.");
            }
            if(pet.getOwner() != null && !pet.getOwner().equals(client)) {
                throw new IllegalArgumentException("This pet already has an owner");
            }
            client.registerPet(pet);

            entityManager.getTransaction().commit();
        } catch (RuntimeException e) {
            if(entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw e;
        } finally {
            if (entityManager != null) entityManager.close();
        }
    }


    public List<User> getUsersBytType(List<Class<? extends User>> types) {
        if(types.isEmpty()) {
            return getAll(User.class, "");
        }

        EntityManager entityManager = entityManagerFactory.createEntityManager();

        try {
            CriteriaBuilder cb = entityManager.getCriteriaBuilder();
            CriteriaQuery<User> query = cb.createQuery(User.class);
            Root<User> root = query.from(User.class);

            query.select(root).where( root.type().in(types) );
            return entityManager.createQuery(query).getResultList();
        } finally {
            if (entityManager != null) entityManager.close();
        }
    }


    public void createRegistration(Integer userId, Integer petId, Integer serviceId, Integer specialistId, PetSize petSize, String date, String time) {
        if (date == null || time == null) {
            throw new IllegalArgumentException("Date and time are required.");
        }
        try {
            LocalDate.parse(date);
            LocalTime.parse(time);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Enter a valid date and time.");
        }

        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();

            User user = userId == null ? null : em.find(User.class, userId);
            if (!(user instanceof Admin) || user.isBlocked()) {
                throw new SecurityException("Only an active admin can create desktop registrations.");
            }
            Pet pet = petId == null ? null : em.find(Pet.class, petId);
            CareService service = serviceId == null ? null : em.find(CareService.class, serviceId, LockModeType.PESSIMISTIC_READ);
            User specialist = specialistId == null ? null : em.find(User.class, specialistId, LockModeType.PESSIMISTIC_WRITE);

            if (pet == null || pet.getOwner() == null) {
                throw new IllegalArgumentException("Choose a pet with an owner.");
            }
            if (pet.getOwner().isBlocked()) {
                throw new IllegalArgumentException("The owner is blocked.");
            }
            if (service == null || !service.isActive() || !service.getCompany().isActive()) {
                throw new IllegalArgumentException("Choose an active service from an active company.");
            }
            if (!service.getPetTypes().contains(pet.getType())) {
                throw new IllegalArgumentException("This service is not available for the selected pet type.");
            }
            if (petSize == null || !service.getPetSizes().contains(petSize)) {
                throw new IllegalArgumentException("This service is not available for the selected pet size.");
            }
            if (specialist == null || specialist.isBlocked()) {
                throw new IllegalArgumentException("Choose an active specialist.");
            }

            Company specialistCompany;
            if (specialist instanceof Vet vet) {
                specialistCompany = vet.getCompany();
            } else if (specialist instanceof Groomer groomer) {
                specialistCompany = groomer.getCompany();
            } else {
                throw new IllegalArgumentException("Choose a vet or groomer.");
            }
            if (specialistCompany == null || !specialistCompany.getId().equals(service.getCompany().getId())
                    || service.getEmployees().stream().noneMatch(employee -> employee.getId().equals(specialistId))) {
                throw new IllegalArgumentException("Specialist must be assigned to this service and company.");
            }

            RegistrationAvailability.check(em, specialistId, date, time, service.getDurationMinutes(), null);

            Registration registration;
            if (specialist instanceof Vet vet) {
                registration = new Registration(date, time, pet.getOwner(), pet, vet);
            } else {
                registration = new Registration(date, time, pet.getOwner(), pet, (Groomer) specialist);
            }
            registration.setService(service);
            registration.setPetSize(petSize);
            em.persist(registration);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void updateRegistrationTime(Integer userId, Integer registrationId, String date, String time) {
        try {
            LocalDate.parse(date);
            LocalTime.parse(time);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("Enter a valid date and time.");
        }
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            User user = userId == null ? null : em.find(User.class, userId);
            if (!(user instanceof Admin) || user.isBlocked()) {
                throw new SecurityException("Only an active admin can edit desktop registrations.");
            }
            Registration registration = registrationId == null ? null : em.find(Registration.class, registrationId);
            if (registration == null) throw new IllegalArgumentException("Registration not found.");
            User employee = registration.getVet() != null ? registration.getVet() : registration.getGroomer();
            if (employee == null) throw new IllegalArgumentException("Registration has no specialist.");
            em.lock(employee, LockModeType.PESSIMISTIC_WRITE);
            em.refresh(registration, LockModeType.PESSIMISTIC_WRITE);
            if (!registration.isCancelled()) {
                RegistrationAvailability.check(em, employee.getId(), date, time,
                        RegistrationAvailability.durationMinutes(registration), registrationId);
            }
            if (registration.getStatus() == RegistrationStatus.IN_PROGRESS || registration.getStatus() == RegistrationStatus.COMPLETED) {
                throw new IllegalStateException("Started or completed registrations cannot be rescheduled.");
            }
            registration.setDate(date);
            registration.setTime(time);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void assignEmployeeToCompany(Integer employeeId, Integer companyId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            Company company = em.find(Company.class, companyId);
            User employee = em.find(User.class, employeeId, LockModeType.PESSIMISTIC_WRITE); //reik lock darbuotoja iki tranzakcijos pabaigos
            if (company == null || employee == null) {
                throw new IllegalArgumentException("Company or employee not found.");
            }
            Company currentCompany;

            if (employee instanceof Vet vet) {
                currentCompany = vet.getCompany();
            } else if (employee instanceof Groomer groomer) {
                currentCompany = groomer.getCompany();
            } else {
                throw new IllegalArgumentException("Choose a vet or groomer.");
            }

            boolean changingCompany = currentCompany == null
                    || !currentCompany.getId().equals(companyId);

            if (changingCompany) {
                long registrationCount = em.createQuery("SELECT COUNT(r) FROM Registration r "
                                        + "WHERE r.vet.id = :employeeId "
                                        + "OR r.groomer.id = :employeeId", Long.class)
                        .setParameter("employeeId", employeeId).getSingleResult();

                if (registrationCount > 0) {
                    throw new IllegalArgumentException("Employee has registrations and cannot change company at this stage.");
                }

                long serviceCount = em.createQuery("SELECT COUNT(s) FROM CareService s "
                                + "JOIN s.employees e WHERE e.id = :employeeId", Long.class)
                        .setParameter("employeeId", employeeId).getSingleResult();
                if (serviceCount > 0) {
                    throw new IllegalArgumentException("Remove employee service assignments before changing company.");
                }
            }

            if (employee instanceof Vet vet) {
                vet.setCompany(company);
            } else if (employee instanceof Groomer groomer) {
                groomer.setCompany(company);
            }

            em.getTransaction().commit();

        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public List<User> getCompanyEmployees(Integer companyId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            List<User> employees = new ArrayList<>();
            employees.addAll(
                    em.createQuery("SELECT v FROM Vet v " + "WHERE v.company.id = :companyId", Vet.class)
                            .setParameter("companyId", companyId)
                            .getResultList()
            );
            employees.addAll(
                    em.createQuery("SELECT g FROM Groomer g " + "WHERE g.company.id = :companyId", Groomer.class)
                            .setParameter("companyId", companyId)
                            .getResultList()
            );
            return employees;
        } finally {
            em.close();
        }
    }

    public List<Company> getManagerCompanies(Integer managerId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            User user = managerId == null ? null : em.find(User.class, managerId);
            if (!(user instanceof Manager) || user.isBlocked()) {
                throw new SecurityException("Manager access denied.");
            }
            return em.createQuery("SELECT c FROM Company c "
                                    + "JOIN FETCH c.manager "
                                    + "WHERE c.manager.id = :managerId "
                                    + "ORDER BY c.name", Company.class).setParameter("managerId", managerId)
                    .getResultList();
        } finally {
            em.close();
        }
    }


    public List<User> getManagerCompanyEmployees(Integer managerId, Integer companyId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            checkManagerCompanyAccess(em, managerId, companyId);

            List<User> employees = new ArrayList<>();
            employees.addAll(em.createQuery("SELECT v FROM Vet v "
                                            + "WHERE v.company.id = :companyId "
                                            + "AND v.company.manager.id = :managerId", Vet.class)
                            .setParameter("companyId", companyId)
                            .setParameter("managerId", managerId)
                            .getResultList()
            );

            employees.addAll(em.createQuery("SELECT g FROM Groomer g "
                                            + "WHERE g.company.id = :companyId "
                                            + "AND g.company.manager.id = :managerId", Groomer.class)
                            .setParameter("companyId", companyId)
                            .setParameter("managerId", managerId)
                            .getResultList()
            );
            return employees;
        } finally {
            em.close();
        }
    }

    private void checkManagerCompanyAccess(EntityManager em, Integer managerId, Integer companyId) {
        User user = managerId == null ? null : em.find(User.class, managerId);
        if (!(user instanceof Manager) || user.isBlocked()) {
            throw new SecurityException("Manager access denied.");
        }

        Company company = companyId == null ? null : em.find(Company.class, companyId);

        if (company == null || !company.getManager().getId().equals(managerId)) {
            throw new SecurityException("Company access denied.");
        }
    }

    //REGISTRATIONS ------------------------------------------------------------------------------------------------------------------------

    public record RegistrationDetails(Registration registration, List<Incident> incidents,
                                      List<RegistrationPhoto> photos) {}

    private Registration findDesktopRegistration(EntityManager em, Integer userId, Integer companyId,
                                                 Integer registrationId, LockModeType lockMode) {
        User user = userId == null ? null : em.find(User.class, userId);
        if (!(user instanceof Admin || user instanceof Manager) || user.isBlocked()) {
            throw new SecurityException("Registration access denied.");
        }
        if (user instanceof Manager) {
            checkManagerCompanyAccess(em, userId, companyId);
        }

        Registration registration = registrationId == null ? null : em.find(Registration.class, registrationId, lockMode);
        if (registration == null) {
            throw new IllegalArgumentException("Registration not found.");
        }

        Company company = registration.getService() != null ? registration.getService().getCompany()
                : registration.getVet() != null ? registration.getVet().getCompany()
                : registration.getGroomer() != null ? registration.getGroomer().getCompany() : null;
        if (companyId != null && (company == null || !companyId.equals(company.getId()))) {
            throw new SecurityException("Registration does not belong to this company.");
        }

        return registration;
    }

    public RegistrationDetails getRegistrationDetails(Integer userId, Integer companyId, Integer registrationId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            Registration registration = findDesktopRegistration(em, userId, companyId, registrationId, LockModeType.NONE);
            Company company = registration.getService() != null ? registration.getService().getCompany()
                    : registration.getVet() != null ? registration.getVet().getCompany()
                    : registration.getGroomer() != null ? registration.getGroomer().getCompany() : null;

            // Rysiai paruosiami dialogui dar pries uzdarant EntityManager.
            Hibernate.initialize(registration.getClient());
            Hibernate.initialize(registration.getPet());
            Hibernate.initialize(registration.getVet());
            Hibernate.initialize(registration.getGroomer());
            Hibernate.initialize(registration.getService());
            Hibernate.initialize(company);

            List<Incident> incidents = em.createQuery("SELECT i FROM Incident i "
                            + "WHERE i.registration.id = :registrationId ORDER BY i.registrationDate, i.id", Incident.class)
                    .setParameter("registrationId", registrationId).getResultList();
            List<RegistrationPhoto> photos = em.createQuery("SELECT p FROM RegistrationPhoto p "
                            + "JOIN FETCH p.uploadedBy WHERE p.registration.id = :registrationId AND p.active = true "
                            + "ORDER BY p.createdAt, p.id", RegistrationPhoto.class)
                    .setParameter("registrationId", registrationId).getResultList();

            return new RegistrationDetails(registration, List.copyOf(incidents), List.copyOf(photos));
        } finally {
            em.close();
        }
    }

    // MESSAGES ----------------------------------------------------------------------------------------------------------------------------
    public List<RegistrationMessage> getRegistrationMessages(Integer userId, Integer companyId, Integer registrationId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            findDesktopRegistration(em, userId, companyId, registrationId, LockModeType.NONE);
            List<RegistrationMessage> messages = em.createQuery("SELECT m FROM RegistrationMessage m "
                            + "JOIN FETCH m.sender WHERE m.registration.id = :id ORDER BY m.sentAt, m.id", RegistrationMessage.class)
                    .setParameter("id", registrationId).getResultList();
            messages.forEach(message -> Hibernate.initialize(message.getReadAt()));
            return messages;
        } finally {
            em.close();
        }
    }

    public void createEditRegistrationMessage(Integer userId, Integer companyId, Integer registrationId,
                                              Integer messageId, String text) {
        if (text == null || text.isBlank() || text.trim().length() > 4000) {
            throw new IllegalArgumentException("Message must contain between 1 and 4000 characters.");
        }
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            Registration registration = findDesktopRegistration(em, userId, companyId, registrationId, LockModeType.PESSIMISTIC_READ);
            User user = em.find(User.class, userId);
            if (!(user instanceof Manager)) throw new SecurityException("Only the company manager can send desktop messages.");

            RegistrationMessage message;
            if (messageId == null) {
                message = new RegistrationMessage();
                message.setRegistration(registration);
                message.setSender(user);
            } else {
                message = findRegistrationMessage(em, registrationId, messageId);
                if (!message.getSender().getId().equals(userId)) throw new SecurityException("Only the sender can edit a message.");
                if (message.isDeleted()) throw new IllegalArgumentException("Message is deleted.");
                message.setEditedAt(LocalDateTime.now());
                message.getReadAt().clear();
            }
            message.setText(text.trim());
            message.getReadAt().put(userId, message.getEditedAt() == null ? message.getSentAt() : message.getEditedAt());
            if (messageId == null) em.persist(message);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    private RegistrationMessage findRegistrationMessage(EntityManager em, Integer registrationId, Integer messageId) {
        RegistrationMessage message = messageId == null ? null : em.find(RegistrationMessage.class, messageId, LockModeType.PESSIMISTIC_WRITE);
        if (message == null) throw new IllegalArgumentException("Message not found.");
        if (!message.getRegistration().getId().equals(registrationId)) throw new SecurityException("Message does not belong to this registration.");
        return message;
    }

    public void deleteRegistrationMessage(Integer userId, Integer companyId, Integer registrationId, Integer messageId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            findDesktopRegistration(em, userId, companyId, registrationId, LockModeType.PESSIMISTIC_READ);
            RegistrationMessage message = findRegistrationMessage(em, registrationId, messageId);
            if (!(em.find(User.class, userId) instanceof Admin) && !message.getSender().getId().equals(userId)) {
                throw new SecurityException("Only the sender or admin can delete a message.");
            }
            message.setDeleted(true);
            message.setText("");
            message.setEditedAt(LocalDateTime.now());
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void markRegistrationMessagesRead(Integer userId, Integer companyId, Integer registrationId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            findDesktopRegistration(em, userId, companyId, registrationId, LockModeType.PESSIMISTIC_READ);
            if (!(em.find(User.class, userId) instanceof Manager)) throw new SecurityException("Only participants can mark messages read.");
            List<RegistrationMessage> messages = em.createQuery("SELECT m FROM RegistrationMessage m WHERE m.registration.id = :id", RegistrationMessage.class)
                    .setParameter("id", registrationId).getResultList();
            for (RegistrationMessage message : messages) {
                em.refresh(message, LockModeType.PESSIMISTIC_WRITE);
                if (!message.isDeleted() && !message.getReadAt().containsKey(userId)) {
                    message.getReadAt().put(userId, LocalDateTime.now());
                }
            }
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    // MODERATION --------------------------------------------------------------------------------------------------------------------------
    private void checkAdminAccess(EntityManager em, Integer userId) {
        User user = userId == null ? null : em.find(User.class, userId);
        if (!(user instanceof Admin) || user.isBlocked()) throw new SecurityException("Active admin access required.");
    }

    public void resetUserPassword(Integer adminId, Integer userId, String newPassword) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            checkAdminAccess(em, adminId);
            User user = userId == null ? null : em.find(User.class, userId, LockModeType.PESSIMISTIC_WRITE);
            if (user == null) throw new IllegalArgumentException("User not found.");

            // Keiciamas tik naujai uzkrauto naudotojo slaptazodis, kiti laukai nelieciami.
            user.setPassword(Passwords.hash(newPassword));
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public List<ProfileComment> getProfileComments(Integer userId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            checkAdminAccess(em, userId);
            return em.createQuery("SELECT c FROM ProfileComment c JOIN FETCH c.author "
                            + "LEFT JOIN FETCH c.company LEFT JOIN FETCH c.employee ORDER BY c.createdAt DESC, c.id DESC", ProfileComment.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public void deleteProfileComment(Integer userId, Integer commentId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            checkAdminAccess(em, userId);
            ProfileComment comment = commentId == null ? null : em.find(ProfileComment.class, commentId, LockModeType.PESSIMISTIC_WRITE);
            if (comment == null) throw new IllegalArgumentException("Comment not found.");
            // Paliekamas irasas ir parent rysys, kad atsakymai nebutu pasalinti.
            comment.setDeleted(true);
            comment.setText("");
            comment.setEditedAt(LocalDateTime.now());
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public List<Review> getReviews(Integer userId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            checkAdminAccess(em, userId);
            return em.createQuery("SELECT r FROM Review r JOIN FETCH r.author JOIN FETCH r.registration "
                            + "LEFT JOIN FETCH r.targetUser LEFT JOIN FETCH r.targetCompany LEFT JOIN FETCH r.targetPet "
                            + "ORDER BY r.createdAt DESC, r.id DESC", Review.class).getResultList();
        } finally {
            em.close();
        }
    }

    public void changeReviewActive(Integer userId, Integer reviewId, boolean active) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            checkAdminAccess(em, userId);
            Review review = reviewId == null ? null : em.find(Review.class, reviewId, LockModeType.PESSIMISTIC_WRITE);
            if (review == null) throw new IllegalArgumentException("Review not found.");
            review.setActive(active);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }


    public List<Registration> getManagerCompanyRegistrations(Integer managerId, Integer companyId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            checkManagerCompanyAccess(em, managerId, companyId);
            return em.createQuery(
                            "SELECT r FROM Registration r "
                                    + "LEFT JOIN FETCH r.service "
                                    + "LEFT JOIN r.vet v "
                                    + "LEFT JOIN r.groomer g "
                                    + "LEFT JOIN v.company vetCompany "
                                    + "LEFT JOIN g.company groomerCompany "
                                    + "WHERE (vetCompany.id = :companyId "
                                    + "AND vetCompany.manager.id = :managerId) "
                                    + "OR (groomerCompany.id = :companyId "
                                    + "AND groomerCompany.manager.id = :managerId) "
                                    + "ORDER BY r.date, r.time, r.id", Registration.class)
                    .setParameter("companyId", companyId)
                    .setParameter("managerId", managerId)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public void changeManagerRegistrationStatus(Integer managerId, Integer companyId, Integer registrationId, boolean confirm) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();

            Company company = companyId == null ? null : em.find(Company.class, companyId, LockModeType.PESSIMISTIC_READ);
            if (company == null) {
                throw new SecurityException("Company access denied.");
            }

            checkManagerCompanyAccess(em, managerId, companyId);

            Registration registration = registrationId == null ? null : em.find(Registration.class, registrationId, LockModeType.PESSIMISTIC_WRITE);

            if (registration == null) {
                throw new IllegalArgumentException("Registration not found.");
            }

            Company registrationCompany = null;

            if (registration.getVet() != null) {
                registrationCompany = registration.getVet().getCompany();
            } else if (registration.getGroomer() != null) {
                registrationCompany = registration.getGroomer().getCompany();
            }

            if (registrationCompany == null || !registrationCompany.getId().equals(companyId)) {
                throw new SecurityException("You cannot change this registration.");}

            if (confirm) {
                registration.confirm();
            } else {
                registration.cancel();
            }

            em.getTransaction().commit();

        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }


    //EMPLOYEE -----------------------------------------------------------------------------------------------------------------------------
    public void createManagerEmployee(Integer managerId, Integer companyId, String name, String phone, String username,
                                      String rawPassword, String specialization, String employeeType) {
        if (name == null || name.isBlank() || username == null || username.isBlank()) {
            throw new IllegalArgumentException("Name and username are required.");
        }
        if (!"Vet".equals(employeeType) && !"Groomer".equals(employeeType)) {
            throw new IllegalArgumentException("Employee must be a Vet or Groomer.");
        }

        EntityManager em = entityManagerFactory.createEntityManager();

        try {
            em.getTransaction().begin();

            Company company = companyId == null ? null : em.find(Company.class, companyId, LockModeType.PESSIMISTIC_READ);

            if (company == null) {
                throw new SecurityException("Company access denied.");
            }

            checkManagerCompanyAccess(em, managerId, companyId);

            String passwordHash = Passwords.hash(rawPassword);
            User employee;
            if ("Vet".equals(employeeType)) {
                Vet vet = new Vet(name.trim(), phone, username.trim(), passwordHash, specialization);
                vet.setCompany(company);
                employee = vet;
            } else {
                Groomer groomer = new Groomer(name.trim(), phone, username.trim(), passwordHash, specialization);
                groomer.setCompany(company);
                employee = groomer;
            }
            em.persist(employee);
            em.getTransaction().commit();

        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;

        } finally {
            em.close();
        }
    }

    public void updateManagerEmployee(Integer managerId, Integer companyId, Integer employeeId, String name, String phone,
                                      String username, String specialization) {
        if (name == null || name.isBlank() || phone == null || phone.isBlank()
                || username == null || username.isBlank()
                || specialization == null || specialization.isBlank()) {
            throw new IllegalArgumentException("All employee fields are required.");
        }
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            Company company = companyId == null ? null : em.find(Company.class, companyId, LockModeType.PESSIMISTIC_READ);
            if (company == null) {
                throw new SecurityException("Company access denied.");
            }

            checkManagerCompanyAccess(em, managerId, companyId);

            User employee = employeeId == null ? null : em.find(User.class, employeeId, LockModeType.PESSIMISTIC_WRITE);
            Company employeeCompany = null;

            if (employee instanceof Vet vet) {
                employeeCompany = vet.getCompany();
            } else if (employee instanceof Groomer groomer) {
                employeeCompany = groomer.getCompany();
            }

            if (employeeCompany == null || !employeeCompany.getId().equals(companyId)) {
                throw new SecurityException("You cannot edit this employee.");
            }

            employee.setName(name.trim());
            employee.setPhone(phone.trim());
            employee.setUsername(username.trim());

            if (employee instanceof Vet vet) {
                vet.setSpecialization(specialization.trim());
            } else if (employee instanceof Groomer groomer) {
                groomer.setSpecialization(specialization.trim());
            }
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    //SERVICES -----------------------------------------------------------------------------------------------------------------------------
    public List<CareService> getCompanyServices(Integer userId, Integer companyId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            User user = userId == null ? null : em.find(User.class, userId);
            if (!(user instanceof Admin || user instanceof Manager) || user.isBlocked()) {
                throw new SecurityException("Service access denied.");
            }

            if (user instanceof Manager) {
                checkManagerCompanyAccess(em, userId, companyId);
                return em.createQuery("SELECT s FROM CareService s JOIN FETCH s.company "
                                + "WHERE s.company.id = :companyId AND s.company.manager.id = :managerId "
                                + "ORDER BY s.name, s.id", CareService.class)
                        .setParameter("companyId", companyId)
                        .setParameter("managerId", userId)
                        .getResultList();
            }

            return em.createQuery("SELECT s FROM CareService s JOIN FETCH s.company "
                            + "WHERE (:companyId IS NULL OR s.company.id = :companyId) "
                            + "ORDER BY s.name, s.id", CareService.class)
                    .setParameter("companyId", companyId)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    private CareService findCareService(EntityManager em, Integer userId, Integer companyId, Integer serviceId,
                                       LockModeType lockMode) {
        User user = userId == null ? null : em.find(User.class, userId);
        if (!(user instanceof Admin || user instanceof Manager) || user.isBlocked()) {
            throw new SecurityException("Service access denied.");
        }
        if (user instanceof Manager) checkManagerCompanyAccess(em, userId, companyId);

        CareService service = serviceId == null ? null : em.find(CareService.class, serviceId, lockMode);
        if (service == null) {
            throw new IllegalArgumentException("Service not found.");
        }
        if (companyId != null && !service.getCompany().getId().equals(companyId)) {
            throw new SecurityException("Service does not belong to this company.");
        }
        return service;
    }

    public List<Registration> getServiceRegistrations(Integer userId, Integer companyId, Integer serviceId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            CareService service = findCareService(em, userId, companyId, serviceId, LockModeType.NONE);
            return em.createQuery("SELECT r FROM Registration r "
                            + "LEFT JOIN FETCH r.client LEFT JOIN FETCH r.pet "
                            + "LEFT JOIN FETCH r.vet LEFT JOIN FETCH r.groomer "
                            + "WHERE r.service.id = :serviceId ORDER BY r.date DESC, r.time DESC, r.id DESC",
                            Registration.class)
                    .setParameter("serviceId", service.getId()).getResultList();
        } finally {
            em.close();
        }
    }

    public void deleteCareService(Integer userId, Integer companyId, Integer serviceId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            CareService service = findCareService(em, userId, companyId, serviceId, LockModeType.PESSIMISTIC_WRITE);
            long count = em.createQuery("SELECT COUNT(r) FROM Registration r WHERE r.service.id = :serviceId", Long.class)
                    .setParameter("serviceId", service.getId()).getSingleResult();
            if (count > 0) {
                throw new IllegalArgumentException("This service has registrations and cannot be deleted. Use Edit service to mark it inactive.");
            }
            em.remove(service);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public CareService getCareService(Integer userId, Integer companyId, Integer serviceId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            CareService service = findCareService(em, userId, companyId, serviceId, LockModeType.NONE);

            Hibernate.initialize(service.getCompany());
            Hibernate.initialize(service.getPetTypes());
            Hibernate.initialize(service.getPetSizes());
            Hibernate.initialize(service.getEmployees());
            return service;
        } finally {
            em.close();
        }
    }

    public void createEditCareService(Integer userId, Integer companyId, Integer serviceId, String name, String description, ServiceType type, ServiceLocation location,
                                      BigDecimal price, int durationMinutes, boolean active, List<PetType> petTypes, List<PetSize> petSizes,
                                      List<Integer> employeeIds) {
        if (name == null || name.isBlank() || name.trim().length() > 255) {
            throw new IllegalArgumentException("Service name is required and cannot exceed 255 characters.");
        }
        if (description != null && description.length() > 2000) {
            throw new IllegalArgumentException("Description cannot exceed 2000 characters.");
        }
        if (type == null || location == null) {
            throw new IllegalArgumentException("Choose a service type and location.");
        }
        if (price == null || price.signum() < 0 || price.compareTo(new BigDecimal("99999999.99")) > 0 || price.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Price must be between 0 and 99999999.99, with up to 2 decimal places.");
        }
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Duration must be greater than 0 minutes.");
        }
        if (petTypes == null || petTypes.isEmpty() || petSizes == null || petSizes.isEmpty() || employeeIds == null) {
            throw new IllegalArgumentException("Choose pet types and sizes, and provide an employee list.");
        }

        List<PetType> selectedPetTypes = new ArrayList<>();
        for (PetType petType : petTypes) {
            if (petType == null) {
                throw new IllegalArgumentException("Pet type cannot be empty.");
            }
            if (!selectedPetTypes.contains(petType)) selectedPetTypes.add(petType);
        }

        List<PetSize> selectedPetSizes = new ArrayList<>();
        for (PetSize petSize : petSizes) {
            if (petSize == null) {
                throw new IllegalArgumentException("Pet size cannot be empty.");
            }
            if (!selectedPetSizes.contains(petSize)) selectedPetSizes.add(petSize);
        }

        List<Integer> selectedEmployeeIds = new ArrayList<>();
        for (Integer employeeId : employeeIds) {
            if (employeeId == null) {
                throw new IllegalArgumentException("Employee ID cannot be empty.");
            }
            if (!selectedEmployeeIds.contains(employeeId)) selectedEmployeeIds.add(employeeId);
        }

        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            User user = userId == null ? null : em.find(User.class, userId);
            if (!(user instanceof Admin || user instanceof Manager) || user.isBlocked()) {
                throw new SecurityException("Service access denied.");
            }
            Company company = companyId == null ? null : em.find(Company.class, companyId, LockModeType.PESSIMISTIC_READ);
            if (company == null) {
                throw new IllegalArgumentException("Company not found.");
            }
            if (user instanceof Manager) checkManagerCompanyAccess(em, userId, companyId);

            CareService service = serviceId == null ? new CareService() : em.find(CareService.class, serviceId, LockModeType.PESSIMISTIC_WRITE);
            if (service == null) {
                throw new IllegalArgumentException("Service not found.");
            }
            if (serviceId != null && !service.getCompany().getId().equals(companyId)) {
                throw new SecurityException("Service does not belong to this company.");
            }

            List<User> employees = new ArrayList<>();
            for (Integer employeeId : selectedEmployeeIds) {
                User employee = em.find(User.class, employeeId, LockModeType.PESSIMISTIC_READ);
                Company employeeCompany;
                if (employee instanceof Vet vet) {
                    employeeCompany = vet.getCompany();
                } else if (employee instanceof Groomer groomer) {
                    employeeCompany = groomer.getCompany();
                } else {
                    throw new IllegalArgumentException("Choose a vet or groomer.");
                }
                if (employee.isBlocked()) {
                    throw new IllegalArgumentException("Cannot assign a blocked employee.");
                }
                if (employeeCompany == null || !employeeCompany.getId().equals(companyId)) {
                    throw new IllegalArgumentException("Employee must belong to the service company.");
                }
                employees.add(employee);
            }

            service.setName(name.trim());
            service.setDescription(description == null ? null : description.trim());
            service.setType(type);
            service.setLocation(location);
            service.setPrice(price);
            service.setDurationMinutes(durationMinutes);
            service.setActive(active);
            service.setCompany(company);
            service.getPetTypes().clear();
            service.getPetTypes().addAll(selectedPetTypes);
            service.getPetSizes().clear();
            service.getPetSizes().addAll(selectedPetSizes);
            service.getEmployees().clear();
            service.getEmployees().addAll(employees);

            if (serviceId == null) em.persist(service);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }


    //SCHEDULES ----------------------------------------------------------------------------------------------------------------------------
    private User findScheduleEmployee(EntityManager em, Integer userId, Integer companyId, Integer employeeId, LockModeType lockMode) {
        User user = userId == null ? null : em.find(User.class, userId);
        if (!(user instanceof Admin || user instanceof Manager) || user.isBlocked()) {
            throw new SecurityException("Work schedule access denied.");
        }
        if (user instanceof Manager) checkManagerCompanyAccess(em, userId, companyId);

        User employee = employeeId == null ? null : em.find(User.class, employeeId, lockMode);
        Company employeeCompany;
        if (employee instanceof Vet vet) {
            employeeCompany = vet.getCompany();
        } else if (employee instanceof Groomer groomer) {
            employeeCompany = groomer.getCompany();
        } else {
            throw new IllegalArgumentException("Choose a vet or groomer.");
        }
        if (companyId != null && (employeeCompany == null || !employeeCompany.getId().equals(companyId))) {
            throw new SecurityException("Employee does not belong to this company.");
        }
        return employee;
    }

    public List<WorkSchedule> getEmployeeWorkSchedules(Integer userId, Integer companyId, Integer employeeId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            User employee = findScheduleEmployee(em, userId, companyId, employeeId, LockModeType.NONE);
            return em.createQuery("SELECT w FROM WorkSchedule w JOIN FETCH w.employee "
                                    + "WHERE w.employee.id = :employeeId", WorkSchedule.class)
                    .setParameter("employeeId", employee.getId()).getResultList().stream()
                    .sorted(Comparator.comparing(WorkSchedule::getDayOfWeek)).toList();
        } finally {
            em.close();
        }
    }

    public void createEditWorkSchedule(Integer userId, Integer companyId, Integer employeeId, Integer scheduleId, DayOfWeek dayOfWeek,
                                       LocalTime startTime, LocalTime endTime, LocalTime breakStart, LocalTime breakEnd, int capacity) {
        WorkScheduleValidation.validate(dayOfWeek, startTime, endTime, breakStart, breakEnd, capacity);

        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            User employee = findScheduleEmployee(em, userId, companyId, employeeId, LockModeType.PESSIMISTIC_WRITE);
            WorkSchedule schedule = scheduleId == null ? new WorkSchedule() : em.find(WorkSchedule.class, scheduleId, LockModeType.PESSIMISTIC_WRITE);
            if (schedule == null) {
                throw new IllegalArgumentException("Work schedule not found.");
            }
            if (scheduleId != null && !schedule.getEmployee().getId().equals(employeeId)) {
                throw new SecurityException("Work schedule does not belong to this employee.");
            }

            long count = em.createQuery("SELECT COUNT(w) FROM WorkSchedule w "
                            + "WHERE w.employee.id = :employeeId AND w.dayOfWeek = :dayOfWeek "
                            + "AND (:scheduleId IS NULL OR w.id <> :scheduleId)", Long.class)
                    .setParameter("employeeId", employee.getId()).setParameter("dayOfWeek", dayOfWeek)
                    .setParameter("scheduleId", scheduleId).getSingleResult();
            if (count > 0) {
                throw new IllegalArgumentException("This employee already has a schedule for the selected day.");
            }

            schedule.setEmployee(employee);
            schedule.setDayOfWeek(dayOfWeek);
            schedule.setStartTime(startTime);
            schedule.setEndTime(endTime);
            schedule.setBreakStart(breakStart);
            schedule.setBreakEnd(breakEnd);
            schedule.setCapacity(capacity);
            if (scheduleId == null) em.persist(schedule);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void deleteWorkSchedule(Integer userId, Integer companyId, Integer employeeId, Integer scheduleId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            findScheduleEmployee(em, userId, companyId, employeeId, LockModeType.PESSIMISTIC_WRITE);
            WorkSchedule schedule = scheduleId == null ? null : em.find(WorkSchedule.class, scheduleId, LockModeType.PESSIMISTIC_WRITE);
            if (schedule == null) {
                throw new IllegalArgumentException("Work schedule not found.");
            }
            if (!schedule.getEmployee().getId().equals(employeeId)) {
                throw new SecurityException("Work schedule does not belong to this employee.");
            }
            em.remove(schedule);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }
}
