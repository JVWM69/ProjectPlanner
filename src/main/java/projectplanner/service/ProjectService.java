package projectplanner.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import projectplanner.Model.*;
import projectplanner.Repository.CRUDRepository;
import projectplanner.Repository.ProjectRepository;
import projectplanner.dto.UserDTO;
import projectplanner.exceptions.EmptyFieldException;
import projectplanner.exceptions.InvalidDateException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final CRUDRepository crudRepository;

    public ProjectService(ProjectRepository projectRepository,CRUDRepository crudRepository) {
        this.projectRepository = projectRepository;
        this.crudRepository = crudRepository;
    }


    public List<Project> getProjects(HttpSession session) {
        // we call repo to extract all realted projects
        return projectRepository.findAllProject(session);
    }

    public List<Node> getUnassignedTasks(HttpSession session) {
        if (!(session.getAttribute("organization_id") instanceof Integer organizationId)) {
            return List.of();
        }
        List<PlanItem> planitems = projectRepository.findUnassignedTasksByOrg(organizationId);
        ArrayList<Node> nodes = new ArrayList<>();
        for(PlanItem i : planitems){
            nodes.add(new Node(i));
        }
        return nodes;
    }


    public List<UserDTO> getUsersWithSkills(HttpSession session) {
        // we get users orgId
        Object orgId = session.getAttribute("organization_id");
        // we then make sure the number is an int and if true we make the new variable
        // organizationId and if not we simply return an empty list
        if (!(orgId instanceof Integer organizationId)) {
            return List.of();
        }
        return projectRepository.findUsersWithSkillsByOrg(organizationId);
    }

    public boolean assignUserToTask(int taskId, Integer userId) {
        // we first grab what org and skill the task requires and check if the user matches
        ProjectRepository.AssignmentRequirement requirement = projectRepository.findTaskRequirement(taskId);
        if(checkUserForSkills(requirement,userId))return projectRepository.assignUserToTask(taskId, userId) > 0;
        return false;
    }

    public ArrayList<Node> findUsers(HttpSession session){
        Object userId = session.getAttribute("user_id");
      List<PlanItem> planitems = projectRepository.findAllTasksByAssigned(userId);
        ArrayList<Node> nodes = new ArrayList<>();
        for(PlanItem i : planitems){
            nodes.add(new Node(i));
        }
        return nodes;
    }

    public List<Task> findBottleNecks(HttpSession session){
        return projectRepository.findBottleneckTasks(session);
    }

    public boolean assignUserToSubTask(int subTaskId, Integer userId) {
        // same thing here just for subtask instead
        ProjectRepository.AssignmentRequirement requirement = projectRepository.findSubTaskRequirement(subTaskId);
        if(checkUserForSkills(requirement,userId))return projectRepository.assignUserToSubTask(subTaskId, userId) > 0;
        return false;
    }

    public Node getProjectTree(int projectId) {
        // we extract the project from id
        Project project = projectRepository.findProjectById(projectId);
        if (project == null) return null;
        // we then call our methods in repo that finds all the sub plan items
        List<SubProject> subProjects = projectRepository.findSubProjects(projectId);
        List<Task> tasks = projectRepository.findTasks(projectId);
        List<SubTask> subTasks = projectRepository.findSubTasks(projectId);

        boolean hasAssignedUsers = false;
        // we check the tasks and subtasks for already assigned users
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
        // we use an if statment to say if hasAssignedUsers == true
        // we call findAssignedUsersForProject but if false
        // we set it equal to map.of() instead of null so we don't get an exception
        Map<Integer, UserDTO> usersById = hasAssignedUsers
                ? projectRepository.findAssignedUsersForProject(projectId)
                : Map.of();

        // we group tasks and subtasks by their parent id so we can look them up instantly without nested loops
        Map<Integer, List<SubTask>> subTasksByTaskId = subTasks.stream()
                .collect(Collectors.groupingBy(SubTask::taskId));
        Map<Integer, List<Task>> tasksBySubProjectId = tasks.stream()
                .collect(Collectors.groupingBy(Task::subProjectId));

        // now we start building the tree from the top down starting with project as the root node
        Node projectNode = new Node(project);
        for (SubProject subProject : subProjects) {
            Node subProjectNode = new Node(subProject);
            // we get all tasks for this subproject or an empty list if there are none
            for (Task task : tasksBySubProjectId.getOrDefault(subProject.id(), List.of())) {
                // if the task has an assigned user we grab them from our map otherwise its just null
                UserDTO taskUser = task.assignedUserId() != null ? usersById.get(task.assignedUserId()) : null;
                Node taskNode = new Node(task, taskUser);

                // we do the exact same for subtasks and attach them to their parent task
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

    private boolean checkUserForSkills(ProjectRepository.AssignmentRequirement requirement,Integer userId){
        // if the task or subtask doesn't even exist in db we return false right away
        if (requirement == null) return false;

        // if a userId is passed in we check they exist belong to the same org and actually have the required skill
        if (userId != null) {
            UserDTO user = projectRepository.findUserWithSkillsById(userId);
            return user != null && user.organizationId() == requirement.organizationId() && user.hasSkill(requirement.requiredSkillId());
        }
        // if userId is null we return true so its possible to unassign a person from a task
        return true;
    }

    public List<Skill> getSkills(HttpSession session) {
        return crudRepository.findSkills(session);
    }

    public boolean processPlanItem(String type, Integer parentId, String name, LocalDate startdate, LocalDate enddate, String description, Integer PL, BigDecimal hours, Integer skill, String assignee, HttpSession session){
        if (type == null || type.isBlank() || name == null || name.isBlank() || startdate == null || enddate == null) {
            throw new EmptyFieldException("All required fields must be filled out");
        }
        if (enddate.isBefore(startdate)) {
            throw new InvalidDateException("End date cannot be before start date");
        }
        switch(type){
            case "PROJECT":
                if (PL == null) {
                    throw new EmptyFieldException("Project leader must be selected");
                }
                return crudRepository.newProject(name,startdate,enddate,description,PL,session);
            case "SUB_PROJECT":
                if (parentId == null) {
                    throw new EmptyFieldException("Parent project is missing");
                }
                return crudRepository.newSubProject(parentId,name,startdate,enddate,description);
            case "TASK":
                if (parentId == null || hours == null) {
                    throw new EmptyFieldException("Estimated hours must be filled out");
                }
                return crudRepository.newTask(parentId,name,startdate,enddate,description,hours,skill);
            case "SUB_TASK":
                if (parentId == null || hours == null) {
                    throw new EmptyFieldException("Estimated hours must be filled out");
                }
                return crudRepository.newSubTask(parentId,name,startdate,enddate,hours,skill);
        }
        return false;
    }

    public boolean deletePlanItem(String type, Integer id, HttpSession session) {
        if (type == null || id == null) return false;
        return switch (type) {
            case "PROJECT" -> crudRepository.deleteProject(id, session);
            case "SUB_PROJECT" -> crudRepository.deleteSubProject(id);
            case "TASK" -> crudRepository.deleteTask(id);
            case "SUB_TASK" -> crudRepository.deleteSubTask(id);
            default -> false;
        };
    }

}
