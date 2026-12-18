package projectplanner.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import projectplanner.service.UserService;
import projectplanner.exceptions.EmptyFieldException;
import projectplanner.exceptions.OrganizationAlreadyExistsException;


@Controller
public class RegisterController {
    private final UserService userService;

    public RegisterController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public String register(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String password,
            @RequestParam(required = false) String companyName,
            @RequestParam(required = false) String cvr_number, ModelMap model) {
        try {
          String email =  userService.registerLogin(username, password, companyName, cvr_number);
            System.out.println("user made");
            model.addAttribute("email", email);
            return "login";

        } catch (EmptyFieldException | OrganizationAlreadyExistsException e){

            model.addAttribute("error", e.getMessage());

            return "register";
        }
    }

    @PostMapping("/register-user")
    public String registerUser(
            @RequestParam(required = false) String fullName,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String password,
            @RequestParam(required = false) String skills, ModelMap model, HttpSession session) {
        if (session.getAttribute("user_id") == null) {
            return "redirect:/login";
        }
        try {
            if (userService.registerUserLogin(username, password, skills, session) == 1) {
                System.out.println("user made");
                model.addAttribute("username", username);
                return "redirect:/dashboard";
            } else {
                System.out.println("error");
                model.addAttribute("error", "Registration failed");
                return "register-user";
            }
        } catch (EmptyFieldException e) {
            model.addAttribute("error", e.getMessage());
            return "register-user";
        }
    }

    @GetMapping("/register")
    public String getRegister(HttpServletResponse response){
        response.setHeader("Cache-Control", "public, max-age=300");
        return "register";
    }

    @GetMapping("/register-user")
    public String getRegisterUser(HttpServletResponse response, HttpSession session){
        if (session.getAttribute("user_id") == null) {
            return "redirect:/";
        }
        return "register-user";
    }


}