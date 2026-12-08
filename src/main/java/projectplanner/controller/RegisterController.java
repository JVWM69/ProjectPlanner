package projectplanner.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import projectplanner.service.UserService;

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
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String cvr_number, ModelMap model) {
        if (userService.registerLogin(username, password, name, cvr_number) == 1) {
            System.out.println("user made");
            model.addAttribute("username", username);
            return "login";
        } else {
            System.out.println("error");
            model.addAttribute("error", "Registration failed");

            return "redirect:/";
        }
    }

    @PostMapping("/register/member")
    public String registerMember(@RequestParam(required = false) String username, @RequestParam(required = false) String password, ModelMap model, HttpSession session){
        if (session.getAttribute("user_id") == null) {
            return "redirect:/login";
        }
        if(userService.registerMemberLogin(username,password,session) == 1) {
            System.out.println("user made");
            model.addAttribute("username", username);
            return "login";
        }else{
            System.out.println("error");
            model.addAttribute("error", "Registration failed");

            return "redirect:/";
        }
    }

    @GetMapping("/register")
    public String getRegister(HttpServletResponse response){
        response.setHeader("Cache-Control", "public, max-age=300");
        return "register";
    }

    @GetMapping("/register/member")
    public String getRegisterMember(HttpServletResponse response, HttpSession session){
        if (session.getAttribute("user_id") == null) {
            return "redirect:/login";
        }
        response.setHeader("Cache-Control", "public, max-age=300");
        return "registerMember";
    }


}