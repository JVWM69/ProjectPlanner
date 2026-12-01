package projectplanner.service;

import org.springframework.stereotype.Service;
import projectplanner.Repository.UserRepository;
import jakarta.servlet.http.HttpSession;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // here we pass the login and register calls straight down to userRepository
    public int checkLogin(String email, String password, HttpSession session) {
        return userRepository.loginCheck(email, password, session);
    }
    public int registerLogin(String username, String password,String name, String cvr_number) {
        System.out.println("service called");
        // registers a brand new organization along with its chef user
        return userRepository.registerCheck(username, password, name, cvr_number);
    }
    public int registerMemberLogin(String username, String password,HttpSession session) {
        System.out.println("service called");
        // registers an employee under the organization currently logged in on the session
        return userRepository.registerMemberCheck(username, password, session);
    }





}
