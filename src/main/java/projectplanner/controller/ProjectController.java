package projectplanner.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import projectplanner.Model.Node;
import projectplanner.Model.Project;
import projectplanner.service.ProjectService;
import projectplanner.service.TimeCalculationService;

import java.util.List;
import java.util.Map;

@Controller
public class ProjectController {

    private final ProjectService projectService;
    private final TimeCalculationService timeCalculationService;

    public ProjectController(ProjectService projectService, TimeCalculationService timeCalculationService) {
        this.projectService = projectService;
        this.timeCalculationService = timeCalculationService;
    }



    @GetMapping("/project")
    public String pickTree(HttpSession session, ModelMap model) {
        List<Project> projects = projectService.getProjects(session);
        model.addAttribute("projects", projects);
        return "pick-project";
    }

    @PostMapping("/project/{projectId}")
    public String pickedTree(@PathVariable int projectId){
        return "redirect:/project/"+projectId;
    }

    @GetMapping("/project/{projectId}")
    public String getTree(@PathVariable int projectId, HttpSession session, ModelMap model) {
        Node projectTree = projectService.getProjectTree(projectId);
        if (projectTree == null) {
            return "redirect:/project/project";
        }
        model.addAttribute("projects", projectTree);
        model.addAttribute("users", projectService.getUsersWithSkills(session));
        model.addAttribute("totalHours", timeCalculationService.calcTotalHours(projectTree));
        model.addAttribute("dailyHours", timeCalculationService.calcDailyHours(projectTree));
        model.addAttribute("dailyHoursPerUser", timeCalculationService.calcDailyHoursPerUser(projectTree));
        model.addAttribute("projectWeekdays", timeCalculationService.getProjectWeekdays(projectTree));
        return "tree";
    }

    @PostMapping("/project/project")
    public String selectProject(@RequestParam int projectId) {
        return "redirect:/projects/" + projectId;
    }

    // TODO: Remove once login page is finished
    @GetMapping("/dev-login")
    public String devLogin(
            @RequestParam(defaultValue = "1") int orgId,
            @RequestParam(defaultValue = "1") int userId,
            HttpSession session,
            ModelMap model
    ) {
        session.setAttribute("organization_id", orgId);
        session.setAttribute("user_id", userId);
        session.setAttribute("organization_name", "Nordic Tech ApS");
        // Load whatever data your dashboard needs here (or redirect:/dashboard if you have @GetMapping("/dashboard"))
        model.addAttribute("projects", projectService.findUsers(session));
        model.addAttribute("bottlenecks",projectService.findBottleNecks(session));
        model.addAttribute("backlog", projectService.getUnassignedTasks());
        model.addAttribute("allProjects", projectService.getProjects(session));
        return "dashboard";
    }


    @GetMapping("/dashboard")
    public String dashBoard(
            HttpSession session,
            ModelMap model) {
        model.addAttribute("projects", projectService.findUsers(session));
        model.addAttribute("bottlenecks",projectService.findBottleNecks(session));
        model.addAttribute("backlog", projectService.getUnassignedTasks());
        model.addAttribute("allProjects", projectService.getProjects(session));
        return "dashboard";
    }


    @GetMapping("/teams")
    public String getTeam(ModelMap model,HttpSession session){
        model.addAttribute("users", projectService.getUsersWithSkills(session));

        return "team";
    }



    @GetMapping("/projects/assign")
    public String getUserToAssign(
            @RequestParam int projectId,
            @RequestParam String type,
            @RequestParam int itemId,
            HttpSession session,
            ModelMap model
    ) {
        model.addAttribute("projectId", projectId);
        model.addAttribute("type", type);
        model.addAttribute("itemId", itemId);
        model.addAttribute("users", projectService.getUsersWithSkills(session));
        return "assignUser";
    }

    @PostMapping("/projects/task/assign")
    public String assignUserToTask(
            @RequestParam int projectId,
            @RequestParam int taskId,
            @RequestParam(required = false) Integer userId,
            RedirectAttributes redirectAttributes
    ) {
        if (!projectService.assignUserToTask(taskId, userId)) {
            redirectAttributes.addFlashAttribute("error", "Could not assign user to task");
        }
        return "redirect:/project/" + projectId;
    }

    @PostMapping("/projects/subtask/assign")
    public String assignUserToSubTask(
            @RequestParam int projectId,
            @RequestParam int subTaskId,
            @RequestParam(required = false) Integer userId,
            RedirectAttributes redirectAttributes
    ) {
        if (!projectService.assignUserToSubTask(subTaskId, userId)) {
            redirectAttributes.addFlashAttribute("error", "Could not assign user to subtask");
        }
        return "redirect:/project/" + projectId;
    }
}
