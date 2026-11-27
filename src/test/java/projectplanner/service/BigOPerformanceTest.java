package projectplanner.service;

import org.junit.jupiter.api.Test;
import projectplanner.Model.*;
import projectplanner.Repository.ProjectRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BigOPerformanceTest {

    @Test
    void measureGetProjectTreeTimeComplexityAndReportBigO() {
        // Vi tester med stigende datamængder (N = samlet antal elementer i træet)
        int[] itemCounts = {1_000, 2_000, 4_000, 8_000, 16_000, 32_000};
        double[] durationsInMillis = new double[itemCounts.length];

        // Opvarmning af JVM (så Just-In-Time compileren ikke forvrænger første måling)
        ProjectService warmupService = createServiceWithSyntheticData(4_000);
        for (int i = 0; i < 40; i++) {
            warmupService.getProjectTree(1);
        }

        System.out.println("\n======================================================================");
        System.out.println("          BIG-O PERFORMANCE REPORT: ProjectService.getProjectTree     ");
        System.out.println("======================================================================");
        System.out.printf("%-12s | %-15s | %-15s | %-15s%n", "N (Items)", "Time (ms)", "Time / N (ns)", "Growth Ratio");
        System.out.println("----------------------------------------------------------------------");

        int repetitions = 30;

        for (int index = 0; index < itemCounts.length; index++) {
            int totalItems = itemCounts[index];
            ProjectService service = createServiceWithSyntheticData(totalItems);

            long startNanos = System.nanoTime();
            Node resultNode = null;
            for (int run = 0; run < repetitions; run++) {
                resultNode = service.getProjectTree(1);
            }
            long elapsedNanos = System.nanoTime() - startNanos;

            assertNotNull(resultNode);

            double averageMillis = (elapsedNanos / (double) repetitions) / 1_000_000.0;
            double nanosPerItem = (elapsedNanos / (double) repetitions) / totalItems;
            durationsInMillis[index] = averageMillis;

            String ratioText = "-";
            if (index > 0) {
                double ratio = durationsInMillis[index] / durationsInMillis[index - 1];
                ratioText = String.format("%.2fx", ratio);
            }

            System.out.printf("%-12d | %-15.3f | %-15.1f | %-15s%n",
                    totalItems, averageMillis, nanosPerItem, ratioText);
        }

        String estimatedBigO = estimateBigONotation(itemCounts, durationsInMillis);

        System.out.println("----------------------------------------------------------------------");
        System.out.println("Estimated Time Complexity : " + estimatedBigO);
        System.out.println("Rule of thumb when N doubles (2x):");
        System.out.println("  - Growth ~ 1.0x -> O(1) Constant");
        System.out.println("  - Growth ~ 2.0x -> O(N) Linear");
        System.out.println("  - Growth ~ 4.0x -> O(N^2) Quadratic (nested loop bottleneck!)");
        System.out.println("======================================================================\n");

        // Sikrer at koden aldrig bliver kvadratisk O(N^2)
        assertNotEquals("O(N^2) - Quadratic time", estimatedBigO);
    }

    @Test
    void verifyGetProjectTreeExecutesInConstantDatabaseQueriesO1() {
        // Tjekker at databasen altid kun kaldes 4 gange (O(1) queries), uanset hvor stort træet er
        final int[] queryCounter = {0};

        ProjectRepository countingRepository = new ProjectRepository(null) {
            @Override
            public Project findProjectById(int projectId) {
                queryCounter[0]++;
                return new Project(1, "Project", LocalDate.now(), LocalDate.now());
            }

            @Override
            public List<SubProject> findSubProjects(int projectId) {
                queryCounter[0]++;
                List<SubProject> subProjects = new ArrayList<>();
                for (int i = 1; i <= 50; i++) {
                    subProjects.add(new SubProject(i, 1, "SubProject " + i));
                }
                return subProjects;
            }

            @Override
            public List<Task> findTasks(int projectId) {
                queryCounter[0]++;
                List<Task> tasks = new ArrayList<>();
                for (int i = 1; i <= 250; i++) {
                    tasks.add(new Task(i, (i % 50) + 1, "Task " + i, BigDecimal.ONE));
                }
                return tasks;
            }

            @Override
            public List<SubTask> findSubTasks(int projectId) {
                queryCounter[0]++;
                List<SubTask> subTasks = new ArrayList<>();
                for (int i = 1; i <= 1000; i++) {
                    subTasks.add(new SubTask(i, (i % 250) + 1, "SubTask " + i, BigDecimal.ONE));
                }
                return subTasks;
            }
        };

        ProjectService service = new ProjectService(countingRepository);
        service.getProjectTree(1);

        System.out.println("Database Queries for 1.301 items: " + queryCounter[0] + " queries -> O(1) Query Complexity");
        assertEquals(4, queryCounter[0]);
        assertTrue(queryCounter[0] <= 4);
    }

    private ProjectService createServiceWithSyntheticData(int totalItems) {
        // Fordel N elementer ud på SubProjects (10%), Tasks (30%) og SubTasks (60%)
        int subProjectCount = Math.max(1, totalItems / 10);
        int taskCount = Math.max(1, (totalItems * 3) / 10);
        int subTaskCount = Math.max(1, totalItems - subProjectCount - taskCount);

        Project project = new Project(1, "Benchmark Project", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        List<SubProject> subProjects = new ArrayList<>(subProjectCount);
        for (int i = 1; i <= subProjectCount; i++) {
            subProjects.add(new SubProject(i, 1, "SubProject " + i));
        }

        List<Task> tasks = new ArrayList<>(taskCount);
        for (int i = 1; i <= taskCount; i++) {
            int parentSubProjectId = ((i - 1) % subProjectCount) + 1;
            tasks.add(new Task(i, parentSubProjectId, "Task " + i, BigDecimal.TEN));
        }

        List<SubTask> subTasks = new ArrayList<>(subTaskCount);
        for (int i = 1; i <= subTaskCount; i++) {
            int parentTaskId = ((i - 1) % taskCount) + 1;
            subTasks.add(new SubTask(i, parentTaskId, "SubTask " + i, BigDecimal.ONE));
        }

        ProjectRepository fastInMemoryRepository = new ProjectRepository(null) {
            @Override
            public Project findProjectById(int projectId) {
                return project;
            }

            @Override
            public List<SubProject> findSubProjects(int projectId) {
                return subProjects;
            }

            @Override
            public List<Task> findTasks(int projectId) {
                return tasks;
            }

            @Override
            public List<SubTask> findSubTasks(int projectId) {
                return subTasks;
            }
        };

        return new ProjectService(fastInMemoryRepository);
    }

    private String estimateBigONotation(int[] sizes, double[] times) {
        // Beregn gennemsnitlig vækstfaktor på de største målinger (N = 4.000 -> 8.000 -> 16.000 -> 32.000)
        double sumRatios = 0.0;
        int count = 0;
        for (int i = 2; i < sizes.length; i++) {
            sumRatios += (times[i] / times[i - 1]);
            count++;
        }
        double averageDoublingRatio = sumRatios / count;

        if (averageDoublingRatio < 1.25) {
            return "O(1) / O(log N) - Constant or Logarithmic time";
        } else if (averageDoublingRatio < 2.85) {
            return "O(N) - Linear time";
        } else if (averageDoublingRatio < 3.40) {
            return "O(N log N) - Log-Linear time";
        } else {
            return "O(N^2) - Quadratic time";
        }
    }
}
