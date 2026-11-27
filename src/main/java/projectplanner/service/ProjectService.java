package projectplanner.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import projectplanner.Model.*;
import projectplanner.Repository.ProjectRepository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProjectService {
    private final ProjectRepository projectRepo;

    public ProjectService(ProjectRepository projectRepo) {
        this.projectRepo = projectRepo;
    }

    public Map<Integer,List<Project>> getProjects(HttpSession session){
        List<Project> project = projectRepo.findAllProject(session);
        return project.stream()
                .collect(Collectors.groupingBy(Project::id));

    }

    public Node getProjectTree(int projectId) {
        Project project = projectRepo.findProjectById(projectId);
        if (project == null) return null;

        List<SubProject> subProjects = projectRepo.findSubProjects(projectId);
        List<Task> tasks = projectRepo.findTasks(projectId);
        List<SubTask> subTasks = projectRepo.findSubTasks(projectId);

        Map<Integer, List<SubTask>> subTasksByTask = subTasks.stream()
                .collect(Collectors.groupingBy(SubTask::taskId));
        Map<Integer, List<Task>> tasksBySubProject = tasks.stream()
                .collect(Collectors.groupingBy(Task::subProjectId));

        Node root = new Node(project);
        for (SubProject sp : subProjects) {
            Node spNode = new Node(sp);
            for (Task t : tasksBySubProject.getOrDefault(sp.id(), List.of())) {
                Node taskNode = new Node(t);
                for (SubTask st : subTasksByTask.getOrDefault(t.id(), List.of())) {
                    taskNode.addChild(new Node(st));
                }
                spNode.addChild(taskNode);
            }
            root.addChild(spNode);
        }
        return root;
    }
}
