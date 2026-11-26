package projectplanner.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import projectplanner.service.TimeCalculationService;

@Controller
public class UserController {
    private final TimeCalculationService timeService;

    public UserController(TimeCalculationService timeService) {
        this.timeService = timeService;
    }


    @PostMapping("/login")
    public String login(@RequestParam(required = false) String username, @RequestParam(required = false) String password, @RequestParam(required = false) String email, HttpSession session, ModelMap model){
        if(timeService.checkLogin(username,password,session,email) == 1) {
            model.addAttribute("username", username);
            System.out.println("login succsess");
            return "redirect:/";
        }else {
            System.out.println("login failed");
            return "redirect:/";
        }
    }

    @PostMapping("/register")
    public String register(@RequestParam(required = false) String username, @RequestParam(required = false) String password,@RequestParam(required = false)String name,@RequestParam(required = false) String cvr_number, ModelMap model){
        if(timeService.registerLogin(username,password,name,cvr_number) == 1) {
            System.out.println("user made");
            model.addAttribute("username", username);
            return "login";
        }else{
            System.out.println("error");
            model.addAttribute("error", "Username already taken");

            return "redirect:/";
        }
    }

    @PostMapping("/register/member")
    public String registerMember(@RequestParam(required = false) String username, @RequestParam(required = false) String password, ModelMap model,HttpSession session){
        if(timeService.registerMemberLogin(username,password,session) == 1) {
            System.out.println("user made");
            model.addAttribute("username", username);
            return "login";
        }else{
            System.out.println("error");
            model.addAttribute("error", "Username already taken");

            return "redirect:/";
        }
    }

    @GetMapping("/login")
    public String getLogin(HttpServletResponse response){
        response.setHeader("Cache-Control", "public, max-age=300");
        return "login";
    }

    @GetMapping("/register")
    public String getRegister(HttpServletResponse response){
        response.setHeader("Cache-Control", "public, max-age=300");
        return "register";
    }

    @GetMapping("/register/member")
    public String getRegisterMemeber(HttpServletResponse response){
        response.setHeader("Cache-Control", "public, max-age=300");
        return "registerMember";
    }




}
