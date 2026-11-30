package projectplanner.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.*;
import projectplanner.Model.Node;
import projectplanner.Model.Project;
import projectplanner.service.ProjectService;

import java.util.List;
import java.util.Map;

@Controller
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }


    @GetMapping("/projects")
    public String pickTree(HttpSession session, ModelMap model) {
        Map<Integer, List<Project>> projects = projectService.getProjects(session);
        model.addAttribute("projects", projects);
        return "projects";
    }

    @PostMapping("/projects/project")
    public String getTree(@RequestParam(required = false) int projectId, HttpSession session, ModelMap model) {
        Node projectTree = projectService.getProjectTree(projectId);
        model.addAttribute("projects", projectTree);
        model.addAttribute("users", projectService.getUsersWithSkills(session));
        return "projects";
    }

    @PostMapping("/projects/task/assign")
    public String assignUserToTask(
            @RequestParam int projectId,
            @RequestParam int taskId,
            @RequestParam(required = false) Integer userId,
            HttpSession session,
            ModelMap model
    ) {
        if (!projectService.assignUserToTask(taskId, userId)) {
            model.addAttribute("error", "Could not assign user to task");
        }
        return getTree(projectId, session, model);
    }

    @PostMapping("/projects/subtask/assign")
    public String assignUserToSubTask(
            @RequestParam int projectId,
            @RequestParam int subTaskId,
            @RequestParam(required = false) Integer userId,
            HttpSession session,
            ModelMap model
    ) {
        if (!projectService.assignUserToSubTask(subTaskId, userId)) {
            model.addAttribute("error", "Could not assign user to subtask");
        }
        return getTree(projectId, session, model);
    }
}
