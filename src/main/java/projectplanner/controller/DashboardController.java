package projectplanner.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import projectplanner.service.DashboardService;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/")
    public String root(
            @RequestParam(required = false) Integer projectId,
            HttpSession session,
            ModelMap model
    ) {
        if (session.getAttribute("organization_id") == null) {
            return "redirect:/login";
        }
        model.addAttribute("dashboard", dashboardService.getDashboard(session, projectId));
        return "dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(
            @RequestParam(required = false) Integer projectId,
            HttpSession session,
            ModelMap model
    ) {
        model.addAttribute("dashboard", dashboardService.getDashboard(session, projectId));
        return "dashboard";
    }
}
