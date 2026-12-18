package projectplanner.service;

import org.springframework.stereotype.Service;
import projectplanner.Repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import projectplanner.exceptions.EmptyFieldException;
import projectplanner.exceptions.OrganizationAlreadyExistsException;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // here we pass the login and register calls straight down to userRepository
    public int checkLogin(String email, String password, HttpSession session) {
        if (email == null || email.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            throw new EmptyFieldException("Email and password must be filled out");
        }
        return userRepository.loginCheck(email, password, session);
    }
    public String registerLogin(String username, String password,String name, String cvr_number) {
        System.out.println("service called");
        if (!OrgCheck(name) || !conditionCheck(username, password)) {
            throw new EmptyFieldException("All required fields must be filled out");
        }
        // registers a brand new organization along with its chef user
        String email = userRepository.registerCheck(username, password, name, cvr_number);

        if (email == null) {
            throw new OrganizationAlreadyExistsException("An organization named '" + name + "' already exists");
        }

        return email;
    }
    public int registerUserLogin(String username, String password, String skills, HttpSession session) {
        System.out.println("service called");
        if (!conditionCheck(username, password)) {
            throw new EmptyFieldException("All required fields must be filled out");
        }
        // registers an employee under the organization currently logged in on the session
        int result = userRepository.registerUserCheck(username, password, skills, session);
        if (result == -1) {
            throw new EmptyFieldException("Username and password must be filled out");
        }
        return result;
    }

    private boolean conditionCheck(String input, String password) {
        // helper to make sure neither username/email nor password is null or just spaces
        if (input == null || input.trim().isEmpty()) {
            return false;
        }
        if (password == null || password.trim().isEmpty()) {
            return false;
        }
        return true;
    }

    private boolean OrgCheck(String name) {
        // org name has to be filled out while cvr can be null if they don't have one yet just not blank spaces
        return name != null && !name.trim().isEmpty();
    }





}
