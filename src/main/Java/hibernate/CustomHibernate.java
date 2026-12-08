package hibernate;


import jakarta.persistence.*;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import models.*;
import security.Passwords;

import java.util.ArrayList;
import java.util.Collections;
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

    public void createRegistration(Integer petId, Integer specialistId, String date, String time) {
        EntityManager em = entityManagerFactory.createEntityManager();

        try {
            em.getTransaction().begin();

            Pet pet = em.find(Pet.class, petId);
            User specialist = em.find(User.class, specialistId);

            if (pet == null || pet.getOwner() == null) {
                throw new IllegalArgumentException("Choose a pet with an owner.");
            }
            if (pet.getOwner().isBlocked()) {
                throw new IllegalArgumentException("The owner is blocked.");
            }
            if (specialist == null || specialist.isBlocked()) {
                throw new IllegalArgumentException("Choose an active specialist.");
            }

            Registration registration;
            if (specialist instanceof Vet vet) {
                registration = new Registration(date, time, pet.getOwner(), pet, vet);
            } else if (specialist instanceof Groomer groomer) {
                registration = new Registration(date, time, pet.getOwner(), pet, groomer);
            } else {
                throw new IllegalArgumentException("Choose a vet or groomer.");
            }

            em.persist(registration);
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


    public List<Registration> getManagerCompanyRegistrations(Integer managerId, Integer companyId) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            checkManagerCompanyAccess(em, managerId, companyId);
            return em.createQuery(
                            "SELECT r FROM Registration r "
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
}
