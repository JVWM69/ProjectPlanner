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
    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public Map<Integer, List<Project>> getProjects(HttpSession session) {
        List<Project> projects = projectRepository.findAllProject(session);
        return projects.stream()
                .collect(Collectors.groupingBy(Project::id));
    }

    public Node getProjectTree(int projectId) {
        Project project = projectRepository.findProjectById(projectId);
        if (project == null) return null;

        List<SubProject> subProjects = projectRepository.findSubProjects(projectId);
        List<Task> tasks = projectRepository.findTasks(projectId);
        List<SubTask> subTasks = projectRepository.findSubTasks(projectId);

        Map<Integer, List<SubTask>> subTasksByTaskId = subTasks.stream()
                .collect(Collectors.groupingBy(SubTask::taskId));
        Map<Integer, List<Task>> tasksBySubProjectId = tasks.stream()
                .collect(Collectors.groupingBy(Task::subProjectId));

        Node projectNode = new Node(project);
        for (SubProject subProject : subProjects) {
            Node subProjectNode = new Node(subProject);
            for (Task task : tasksBySubProjectId.getOrDefault(subProject.id(), List.of())) {
                Node taskNode = new Node(task);
                for (SubTask subTask : subTasksByTaskId.getOrDefault(task.id(), List.of())) {
                    taskNode.addChild(new Node(subTask));
                }
                subProjectNode.addChild(taskNode);
            }
            projectNode.addChild(subProjectNode);
        }
        return projectNode;
    }
}
