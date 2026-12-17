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
    public int registerLogin(String username, String password,String name, String cvr_number) {
        System.out.println("service called");
        // registers a brand new organization along with its chef user
        int result = userRepository.registerCheck(username, password, name, cvr_number);

        if (result == -1) {
            throw new EmptyFieldException("All required fields must be filled out");
        }
        if (result == 0) {
            throw new OrganizationAlreadyExistsException("An organization named '" + name + "' already exists");
        }
        return result;
    }
    public int registerUserLogin(String username, String password, HttpSession session) {
        System.out.println("service called");
        // registers an employee under the organization currently logged in on the session
        int result = userRepository.registerUserCheck(username, password, session);
        if (result == -1) {
            throw new EmptyFieldException("Username and password must be filled out");
        }
        return result;
    }





}
