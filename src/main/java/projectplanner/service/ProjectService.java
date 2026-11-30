package projectplanner.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import projectplanner.Model.*;
import projectplanner.Repository.ProjectRepository;
import projectplanner.dto.UserDTO;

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

    public List<UserDTO> getUsersWithSkills(HttpSession session) {
        Object orgId = session.getAttribute("organization_id");
        if (!(orgId instanceof Integer organizationId)) {
            return List.of();
        }
        return projectRepository.findUsersWithSkillsByOrg(organizationId);
    }

    public boolean assignUserToTask(int taskId, Integer userId) {
        ProjectRepository.AssignmentRequirement requirement = projectRepository.findTaskRequirement(taskId);
        if (requirement == null) return false;

        if (userId != null) {
            UserDTO user = projectRepository.findUserWithSkillsById(userId);
            if (user == null || user.organizationId() != requirement.organizationId() || !user.hasSkill(requirement.requiredSkillId())) {
                return false;
            }
        }
        return projectRepository.assignUserToTask(taskId, userId) > 0;
    }

    public boolean assignUserToSubTask(int subTaskId, Integer userId) {
        ProjectRepository.AssignmentRequirement requirement = projectRepository.findSubTaskRequirement(subTaskId);
        if (requirement == null) return false;

        if (userId != null) {
            UserDTO user = projectRepository.findUserWithSkillsById(userId);
            if (user == null || user.organizationId() != requirement.organizationId() || !user.hasSkill(requirement.requiredSkillId())) {
                return false;
            }
        }
        return projectRepository.assignUserToSubTask(subTaskId, userId) > 0;
    }

    public Node getProjectTree(int projectId) {
        Project project = projectRepository.findProjectById(projectId);
        if (project == null) return null;

        List<SubProject> subProjects = projectRepository.findSubProjects(projectId);
        List<Task> tasks = projectRepository.findTasks(projectId);
        List<SubTask> subTasks = projectRepository.findSubTasks(projectId);

        boolean hasAssignedUsers = false;
        for (Task task : tasks) {
            if (task.assignedUserId() != null) {
                hasAssignedUsers = true;
                break;
            }
        }
        if (!hasAssignedUsers) {
            for (SubTask subTask : subTasks) {
                if (subTask.assignedUserId() != null) {
                    hasAssignedUsers = true;
                    break;
                }
            }
        }
        Map<Integer, UserDTO> usersById = hasAssignedUsers
                ? projectRepository.findAssignedUsersForProject(projectId)
                : Map.of();

        Map<Integer, List<SubTask>> subTasksByTaskId = subTasks.stream()
                .collect(Collectors.groupingBy(SubTask::taskId));
        Map<Integer, List<Task>> tasksBySubProjectId = tasks.stream()
                .collect(Collectors.groupingBy(Task::subProjectId));

        Node projectNode = new Node(project);
        for (SubProject subProject : subProjects) {
            Node subProjectNode = new Node(subProject);
            for (Task task : tasksBySubProjectId.getOrDefault(subProject.id(), List.of())) {
                UserDTO taskUser = task.assignedUserId() != null ? usersById.get(task.assignedUserId()) : null;
                Node taskNode = new Node(task, taskUser);
                for (SubTask subTask : subTasksByTaskId.getOrDefault(task.id(), List.of())) {
                    UserDTO subTaskUser = subTask.assignedUserId() != null ? usersById.get(subTask.assignedUserId()) : null;
                    taskNode.addChild(new Node(subTask, subTaskUser));
                }
                subProjectNode.addChild(taskNode);
            }
            projectNode.addChild(subProjectNode);
        }
        return projectNode;
    }
}
