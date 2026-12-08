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
    void calcTotalHoursSumsLeafNodesWithoutDoubleCountingParentTasks() {
        Project project = new Project(1, "Alpha", LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 6));
        Node root = new Node(project);

        Node subProject = new Node(new SubProject(10, 1, "Backend"));
        // Task 1 has 8h estimate AND two subtasks (3h + 5h = 8h) -> should count 8h, not 16h
        Node taskWithSubTasks = new Node(new Task(100, 10, "API", new BigDecimal("8.00")));
        taskWithSubTasks.addChild(new Node(new SubTask(1000, 100, "Endpoints", new BigDecimal("3.00"))));
        taskWithSubTasks.addChild(new Node(new SubTask(1001, 100, "Validation", new BigDecimal("5.00"))));

        // Task 2 has no subtasks -> leaf node, counts 12h directly
        Node standaloneTask = new Node(new Task(101, 10, "Database", new BigDecimal("12.00")));

        subProject.addChild(taskWithSubTasks);
        subProject.addChild(standaloneTask);
        root.addChild(subProject);

        assertEquals(new BigDecimal("20.00"), service.calcTotalHours(root));
    }

    @Test
    void calcDailyHoursAndPerUserCountsOnlyWeekdaysAndCombinesMultipleTasksPerUser() {
        // Mon 2026-03-02 to Sun 2026-03-15 = 14 calendar days, 10 weekdays
        Project project = new Project(1, "Two-Week Sprint", LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 15));
        Node root = new Node(project);
        Node subProject = new Node(new SubProject(10, 1, "Phase 1"));

        UserDTO anders = new UserDTO(1, 1, "anders", "Anders", "EMPLOYEE", new BigDecimal("7.40"), List.of());
        UserDTO bente = new UserDTO(2, 1, "bente", "Bente", "EMPLOYEE", new BigDecimal("7.40"), List.of());

        // Anders is on Task A (30h) AND SubTask B1 (10h) = 40h total -> 4.0h/day
        Node taskA = new Node(new Task(100, 10, "Task A", new BigDecimal("30.00")), anders);

        // Task B has Anders on SubTask B1 (10h) and Bente inherited/assigned on SubTask B2 (20h) -> Bente = 2.0h/day
        Node taskB = new Node(new Task(101, 10, "Task B", new BigDecimal("30.00")), bente);
        taskB.addChild(new Node(new SubTask(1000, 101, "SubTask B1", new BigDecimal("10.00")), anders));
        taskB.addChild(new Node(new SubTask(1001, 101, "SubTask B2", new BigDecimal("20.00")))); // inherits bente

        subProject.addChild(taskA);
        subProject.addChild(taskB);
        root.addChild(subProject);

        // Total = 60h across 2 unique people over 10 weekdays -> 60 / (2 * 10) = 3.0h/day average
        assertEquals(3.0, service.calcDailyHours(root), 0.0001);

        Map<UserDTO, Double> perUser = service.calcDailyHoursPerUser(root);
        assertEquals(2, perUser.size());
        assertEquals(4.0, perUser.get(anders), 0.0001);
        assertEquals(2.0, perUser.get(bente), 0.0001);
    }

    @Test
    void handlesNullAndWeekendOnlyDatesSafely() {
        assertEquals(BigDecimal.ZERO, service.calcTotalHours(null));
        assertEquals(0.0, service.calcDailyHours(null));
        assertTrue(service.calcDailyHoursPerUser(null).isEmpty());

        // Saturday to Sunday -> fallback to 1 day (no division by zero)
        Project weekendProject = new Project(1, "Hackathon", LocalDate.of(2026, 3, 7), LocalDate.of(2026, 3, 8));
        Node root = new Node(weekendProject);
        Node sp = new Node(new SubProject(10, 1, "SP"));
        sp.addChild(new Node(new Task(100, 10, "Task", new BigDecimal("6.00"))));
        root.addChild(sp);

        assertEquals(6.0, service.calcDailyHours(root), 0.0001);
    }

    @Test
    void getProjectWeekdaysCountsWeekdaysAndFallsBackToOneOnNullOrWeekend() {
        assertEquals(1L, service.getProjectWeekdays(null));

        Project twoWeeks = new Project(1, "Sprint", LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 15));
        assertEquals(10L, service.getProjectWeekdays(new Node(twoWeeks)));

        Project weekendOnly = new Project(2, "Weekend", LocalDate.of(2026, 3, 7), LocalDate.of(2026, 3, 8));
        assertEquals(1L, service.getProjectWeekdays(new Node(weekendOnly)));
    }
}
