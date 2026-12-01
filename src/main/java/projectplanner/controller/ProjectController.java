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

    @GetMapping("/projects")
    public String pickTree(HttpSession session, ModelMap model) {
        Map<Integer, List<Project>> projects = projectService.getProjects(session);
        model.addAttribute("projects", projects);
        return "projects";
    }

    @GetMapping("/projects/{projectId}")
    public String getTree(@PathVariable int projectId, HttpSession session, ModelMap model) {
        Node projectTree = projectService.getProjectTree(projectId);
        if (projectTree == null) {
            return "redirect:/projects";
        }
        model.addAttribute("projects", projectTree);
        model.addAttribute("users", projectService.getUsersWithSkills(session));
        model.addAttribute("totalHours", timeCalculationService.calcTotalHours(projectTree));
        model.addAttribute("dailyHours", timeCalculationService.calcDailyHours(projectTree));
        model.addAttribute("dailyHoursPerUser", timeCalculationService.calcDailyHoursPerUser(projectTree));
        return "projects";
    }

    @PostMapping("/projects/project")
    public String selectProject(@RequestParam int projectId) {
        return "redirect:/projects/" + projectId;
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
        return "redirect:/projects/" + projectId;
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
        return "redirect:/projects/" + projectId;
    }
}
