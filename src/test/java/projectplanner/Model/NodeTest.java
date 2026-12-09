package projectplanner.Model;

import org.junit.jupiter.api.Test;
import projectplanner.dto.UserDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NodeTest {

    @Test
    void nodeHoldsPlanItemAndStartsWithEmptyChildren() {
        Project project = new Project(1, "Alpha Project", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30));
        Node projectNode = new Node(project);

        assertEquals(project, projectNode.getItem());
        assertEquals(1, projectNode.getItem().id());
        assertEquals("Alpha Project", projectNode.getItem().title());
        assertTrue(projectNode.getChildren().isEmpty());
        assertNull(projectNode.getAssignedUser());
    }

    @Test
    void addChildBuildsFullProjectHierarchy() {
        Project project = new Project(1, "Alpha Project", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30));
        SubProject subProject = new SubProject(10, 1, "Backend Phase");
        Task task = new Task(100, 10, "Build Repository", new BigDecimal("12.50"));
        SubTask subTask = new SubTask(1000, 100, "Write SQL queries", new BigDecimal("4.25"));

        Node projectNode = new Node(project);
        Node subProjectNode = new Node(subProject);
        Node taskNode = new Node(task);
        Node subTaskNode = new Node(subTask);

        taskNode.addChild(subTaskNode);
        subProjectNode.addChild(taskNode);
        projectNode.addChild(subProjectNode);

        assertEquals(1, projectNode.getChildren().size());
        Node actualSubProjectNode = projectNode.getChildren().get(0);
        assertEquals(subProject, actualSubProjectNode.getItem());

        assertEquals(1, actualSubProjectNode.getChildren().size());
        Node actualTaskNode = actualSubProjectNode.getChildren().get(0);
        assertEquals(task, actualTaskNode.getItem());

        assertEquals(1, actualTaskNode.getChildren().size());
        Node actualSubTaskNode = actualTaskNode.getChildren().get(0);
        assertEquals(subTask, actualSubTaskNode.getItem());
        assertTrue(actualSubTaskNode.getChildren().isEmpty());
    }

    @Test
    void nodeStoresAssignedUserAndUserDtoChecksSkills() {
        Skill javaSkill = new Skill(1, "Java");
        UserDTO user = new UserDTO(5, 1, "sofie", "Sofie Holm", "EMPLOYEE", new BigDecimal("7.40"), List.of(javaSkill));
        Task task = new Task(100, 10, "Implement Service", new BigDecimal("6.00"), 5, 1);

        Node taskNode = new Node(task, user);

        assertEquals(user, taskNode.getAssignedUser());
        assertTrue(user.hasSkill(null));
        assertTrue(user.hasSkill(1));
        assertFalse(user.hasSkill(99));
    }
}
