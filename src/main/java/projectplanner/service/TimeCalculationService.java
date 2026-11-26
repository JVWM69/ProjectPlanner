package projectplanner.service;

import org.springframework.stereotype.Service;
import projectplanner.Repository.UserRepository;
import jakarta.servlet.http.HttpSession;

@Service
public class TimeCalculationService {
    private final UserRepository userRepository;

    public TimeCalculationService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public int checkLogin(String username, String password, HttpSession session, String email) {
        return userRepository.loginCheck(username, password, session, email);
    }
    public int registerLogin(String username, String password, String email,String name, String cvr_number) {
        System.out.println("service called");
        return userRepository.registerCheck(username, password, email, name, cvr_number);
    }
    public int registerMemberLogin(String username, String password, String email,HttpSession session) {
        System.out.println("service called");
        return userRepository.registerMemberCheck(username, password, email, session);
    }


}
