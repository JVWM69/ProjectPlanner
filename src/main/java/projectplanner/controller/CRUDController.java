package projectplanner.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import projectplanner.service.ProjectService;


import java.math.BigDecimal;
import java.time.LocalDate;


@Controller
public class CRUDController {

    private final ProjectService projectService;


    public CRUDController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping("/addPlanItem")
    public String showAddPlanItem(
            @RequestParam String type,
            @RequestParam(required = false) Integer parentId,
            HttpSession session,
            Model model
    ) {
        if (session.getAttribute("user_id") == null) {
            return "redirect:/login";
        }
        model.addAttribute("type", type);
        model.addAttribute("parentId", parentId);
        model.addAttribute("users", projectService.getUsersWithSkills(session));
        model.addAttribute("skills", projectService.getSkills(session));
        return "add-planitem";
    }

    @PostMapping("/addPlanItem")
    public String AddPlanItem(@RequestParam String type, @RequestParam(required = false) Integer parentId,
                              HttpSession session,
                              Model model,
                              @RequestParam String title,
                              @RequestParam LocalDate startDate,
                              @RequestParam LocalDate endDate,
                              @RequestParam(required = false) String description,
                              @RequestParam(required = false) Integer projectLeaderId,
                              @RequestParam(required = false) BigDecimal estimatedHours,
                              @RequestParam(required = false) Integer requiredSkillId,
                              @RequestParam(required = false) String assignee
                              ){
        if (session.getAttribute("user_id") == null) {
            return "redirect:/login";
        }

        if(!projectService.processPlanItem(type, parentId, title, startDate, endDate, description, projectLeaderId, estimatedHours, requiredSkillId, assignee, session)){
            model.addAttribute("type", type);
            model.addAttribute("parentId", parentId);
            model.addAttribute("users", projectService.getUsersWithSkills(session));
            model.addAttribute("skills", projectService.getSkills(session));
            return "add-planitem";
        }
        return "redirect:/project";
    }

    @PostMapping("/deletePlanItem")
    public String deletePlanItem(
            @RequestParam String type,
            @RequestParam Integer id,
            @RequestParam(required = false) Integer projectId,
            HttpSession session
    ) {
        if (session.getAttribute("user_id") == null) {
            return "redirect:/login";
        }
        projectService.deletePlanItem(type, id, session);
        if ("PROJECT".equals(type) || projectId == null) {
            return "redirect:/project";
        }
        return "redirect:/project/" + projectId;
    }
}
