package web.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import models.Admin;
import models.Client;
import models.Groomer;
import models.Manager;
import models.User;
import models.Vet;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import web.controller.AccountController;
import web.controller.CareServiceController;
import web.controller.CompanyController;
import web.controller.HealthController;
import web.controller.PetController;
import web.controller.RegistrationController;
import web.controller.WorkScheduleController;
import web.controller.MessageController;
import web.controller.ExecutionController;
import web.controller.ReviewController;
import web.controller.CommentController;

import web.repository.UserRepository;

//sesijos tikrinimas(naudotojo ID + blokavimas + teiese)
@Component
public class SessionInterceptor implements HandlerInterceptor {
    private final UserRepository users;

    public SessionInterceptor(UserRepository users) {
        this.users = users;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod) || isPublic(handlerMethod)) {
            return true;
        }

        HttpSession session = request.getSession(false);
        Object userId = session == null ? null : session.getAttribute("userId");
        if (!(userId instanceof Integer id)) {
            if (session != null) {session.invalidate();}
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in.");
        }

        User user = users.findById(id).orElse(null);
        if (user == null) {
            session.invalidate();
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in again.");
        }
        if (user.isBlocked()) {
            session.invalidate();
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account is blocked.");
        }

        boolean ownAccount = handlerMethod.getBeanType() == AccountController.class
                && handlerMethod.getMethod().getName().equals("getCurrentUser");

        boolean clientPets = user instanceof Client && handlerMethod.getBeanType() == PetController.class;

        boolean serviceRead = handlerMethod.getBeanType() == CareServiceController.class && request.getMethod().equals("GET")
                && (user instanceof Client || user instanceof Vet || user instanceof Groomer || user instanceof Manager);

        boolean serviceLocationWrite = user instanceof Manager && handlerMethod.getBeanType() == CareServiceController.class
                && request.getMethod().equals("PATCH") && handlerMethod.getMethod().getName().equals("location");

        boolean registrationRead = handlerMethod.getBeanType() == RegistrationController.class && request.getMethod().equals("GET")
                && (user instanceof Client || user instanceof Vet || user instanceof Groomer || user instanceof Manager);
        boolean clientRegistration = user instanceof Client && handlerMethod.getBeanType() == RegistrationController.class
                && request.getMethod().equals("POST") && handlerMethod.getMethod().getName().equals("createRegistration");

        boolean registrationCancel = handlerMethod.getBeanType() == RegistrationController.class
                && request.getMethod().equals("POST") && handlerMethod.getMethod().getName().equals("cancelRegistration")
                && (user instanceof Client || user instanceof Vet || user instanceof Groomer || user instanceof Manager);

        boolean registrationConfirm = handlerMethod.getBeanType() == RegistrationController.class
                && request.getMethod().equals("POST") && handlerMethod.getMethod().getName().equals("confirmRegistration")
                && (user instanceof Vet || user instanceof Groomer || user instanceof Manager);

        boolean featureAccess = (handlerMethod.getBeanType() == WorkScheduleController.class
                || handlerMethod.getBeanType() == MessageController.class || handlerMethod.getBeanType() == ExecutionController.class
                || handlerMethod.getBeanType() == CompanyController.class || handlerMethod.getBeanType() == ReviewController.class || handlerMethod.getBeanType() == CommentController.class)
                && (user instanceof Client || user instanceof Vet || user instanceof Groomer || user instanceof Manager);

        // Kitu roliu prieiga bus atveriama kartu su duomenu priklausymo patikromis.
        if (!(user instanceof Admin) && !ownAccount && !clientPets && !registrationRead && !clientRegistration && !registrationCancel && !registrationConfirm && !serviceRead && !featureAccess && !serviceLocationWrite) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have permission for this action.");
        }

        request.setAttribute("currentUser", user);
        return true;
    }

    private boolean isPublic(HandlerMethod handlerMethod) {
        if (handlerMethod.getBeanType() == HealthController.class) {
            return true;
        }
        if (handlerMethod.getBeanType() != AccountController.class) {
            return false;
        }

        String method = handlerMethod.getMethod().getName();
        return method.equals("login") || method.equals("logout") || method.equals("createClient");
    }
}
