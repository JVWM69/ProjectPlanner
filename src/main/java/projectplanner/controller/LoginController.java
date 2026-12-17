package projectplanner.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import projectplanner.exceptions.EmptyFieldException;
import projectplanner.exceptions.InvalidPasswordException;
import projectplanner.exceptions.UserNotFoundException;
import projectplanner.service.UserService;

@Controller
public class LoginController {
    private final UserService userService;

    public LoginController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/")
    public String getHome() {
        return "frontpage";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String password, HttpSession session, ModelMap model){
        try {
            if(userService.checkLogin(email,password,session) == 1) {
                model.addAttribute("email", email);
                System.out.println("login success");
                return "redirect:/dashboard";
            }
        } catch (EmptyFieldException | UserNotFoundException | InvalidPasswordException e) {
            model.addAttribute("error", e.getMessage());
            return "login";
        }
        return "login";
    }

    @GetMapping("/login")
    public String getLogin(HttpServletResponse response){
        response.setHeader("Cache-Control", "public, max-age=300");
        return "login";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session){
        if (session != null) {
            session.invalidate();
        }

        return "redirect:/";
    }

}
