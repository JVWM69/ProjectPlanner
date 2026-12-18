package projectplanner.service;

import org.junit.jupiter.api.Test;
import projectplanner.Model.*;
import projectplanner.dto.UserDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TimeCalculationServiceTest {

    private final TimeCalculationService service = new TimeCalculationService();

    @Test
    void calcTotalHoursSumsLeafNodesWithoutDoubleCounting() {
        Project project = new Project(1, "Alpha", LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 6));
        Node root = new Node(project);

        Node subProject = new Node(new SubProject(10, 1, "Backend"));
        Node taskWithSubTasks = new Node(new Task(100, 10, "API", new BigDecimal("8.00")));
        taskWithSubTasks.addChild(new Node(new SubTask(1000, 100, "Endpoints", new BigDecimal("3.00"))));
        taskWithSubTasks.addChild(new Node(new SubTask(1001, 100, "Validation", new BigDecimal("5.00"))));

        Node standaloneTask = new Node(new Task(101, 10, "Database", new BigDecimal("12.00")));

        subProject.addChild(taskWithSubTasks);
        subProject.addChild(standaloneTask);
        root.addChild(subProject);

        assertEquals(new BigDecimal("20.00"), service.calcTotalHours(root));
    }

    @Test
    void calcDailyHoursAndPerUserUsesWeekdaysAndInheritedUser() {
        // Mon 2026-03-02 to Sun 2026-03-15 = 10 weekdays
        Project project = new Project(1, "Two-Week Sprint", LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 15));
        Node root = new Node(project);
        Node subProject = new Node(new SubProject(10, 1, "Phase 1"));

        UserDTO anders = new UserDTO(1, 1, "anders", "Anders", "EMPLOYEE", new BigDecimal("7.40"), List.of());
        UserDTO bente = new UserDTO(2, 1, "bente", "Bente", "EMPLOYEE", new BigDecimal("7.40"), List.of());

        Node taskA = new Node(new Task(100, 10, "Task A", new BigDecimal("30.00")), anders);

        Node taskB = new Node(new Task(101, 10, "Task B", new BigDecimal("30.00")), bente);
        taskB.addChild(new Node(new SubTask(1000, 101, "SubTask B1", new BigDecimal("10.00")), anders));
        taskB.addChild(new Node(new SubTask(1001, 101, "SubTask B2", new BigDecimal("20.00")))); // inherits bente

        subProject.addChild(taskA);
        subProject.addChild(taskB);
        root.addChild(subProject);

        // Total = 60h across 2 unique people over 10 weekdays -> 60 / (2 * 10) = 3.0h/day
        assertEquals(3.0, service.calcDailyHours(root), 0.0001);

        Map<UserDTO, Double> perUser = service.calcDailyHoursPerUser(root);
        assertEquals(2, perUser.size());
        assertEquals(4.0, perUser.get(anders), 0.0001);
        assertEquals(2.0, perUser.get(bente), 0.0001);
    }
}
