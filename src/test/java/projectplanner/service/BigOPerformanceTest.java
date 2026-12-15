package projectplanner.service;

import org.junit.jupiter.api.Test;
import projectplanner.Model.*;
import projectplanner.Repository.ProjectRepository;
import projectplanner.dto.UserDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BigOPerformanceTest {

    @Test
    void getProjectTreeUsesConstantDatabaseQueries() {
        for (int totalItems : new int[]{10, 1_000}) {
            int[] queryCounter = {0};
            ProjectService service = createServiceWithSyntheticData(totalItems, queryCounter);

            Node root = service.getProjectTree(1);
            assertNotNull(root);
            assertEquals(5, queryCounter[0]);
        }
    }

    @Test
    void getProjectTreeScalesLinearlyInMemory() {
        ProjectService warmupService = createServiceWithSyntheticData(5_000, new int[1]);
        for (int i = 0; i < 30; i++) {
            assertNotNull(warmupService.getProjectTree(1));
        }

        double avg5kNanos = measureAverageNanos(createServiceWithSyntheticData(5_000, new int[1]), 10);
        double avg50kNanos = measureAverageNanos(createServiceWithSyntheticData(50_000, new int[1]), 10);

        double ratio = avg50kNanos / avg5kNanos;
        System.out.printf("5,000 items: %.3f ms | 50,000 items: %.3f ms | ratio: %.2fx%n",
                avg5kNanos / 1_000_000.0, avg50kNanos / 1_000_000.0, ratio);

        assertTrue(ratio < 35.0, "Expected linear O(N) scaling (ratio < 35.0), but got " + ratio);
    }

    private double measureAverageNanos(ProjectService service, int runs) {
        long startNanos = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            assertNotNull(service.getProjectTree(1));
        }
        return (System.nanoTime() - startNanos) / (double) runs;
    }

    private ProjectService createServiceWithSyntheticData(int totalItems, int[] queryCounter) {
        int subProjectCount = Math.max(1, totalItems / 10);
        int taskCount = Math.max(1, (totalItems * 3) / 10);
        int subTaskCount = Math.max(1, totalItems - subProjectCount - taskCount);
        int userCount = Math.max(5, totalItems / 100);

        Project project = new Project(1, "Benchmark Project", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        List<SubProject> subProjects = new ArrayList<>(subProjectCount);
        for (int i = 1; i <= subProjectCount; i++) {
            subProjects.add(new SubProject(i, 1, "SubProject " + i));
        }

        List<Task> tasks = new ArrayList<>(taskCount);
        for (int i = 1; i <= taskCount; i++) {
            int parentSubProjectId = ((i - 1) % subProjectCount) + 1;
            int assignedUserId = ((i - 1) % userCount) + 1;
            tasks.add(new Task(i, parentSubProjectId, "Task " + i, BigDecimal.TEN, assignedUserId, 1));
        }

        List<SubTask> subTasks = new ArrayList<>(subTaskCount);
        for (int i = 1; i <= subTaskCount; i++) {
            int parentTaskId = ((i - 1) % taskCount) + 1;
            int assignedUserId = ((i - 1) % userCount) + 1;
            subTasks.add(new SubTask(i, parentTaskId, "SubTask " + i, BigDecimal.ONE, assignedUserId, 1));
        }

        List<Skill> defaultSkills = List.of(new Skill(1, "Java"));
        Map<Integer, UserDTO> usersById = new HashMap<>(userCount * 2);
        for (int i = 1; i <= userCount; i++) {
            usersById.put(i, new UserDTO(
                    i, 1, "user" + i, "User " + i, "EMPLOYEE", new BigDecimal("7.40"), defaultSkills));
        }

        ProjectRepository stubRepository = new ProjectRepository(null) {
            @Override
            public Project findProjectById(int projectId) {
                queryCounter[0]++;
                return project;
            }

            @Override
            public List<SubProject> findSubProjects(int projectId) {
                queryCounter[0]++;
                return subProjects;
            }

            @Override
            public List<Task> findTasks(int projectId) {
                queryCounter[0]++;
                return tasks;
            }

            @Override
            public List<SubTask> findSubTasks(int projectId) {
                queryCounter[0]++;
                return subTasks;
            }

            @Override
            public Map<Integer, UserDTO> findAssignedUsersForProject(int projectId) {
                queryCounter[0]++;
                return usersById;
            }
        };

        return new ProjectService(stubRepository, null);
    }
}
