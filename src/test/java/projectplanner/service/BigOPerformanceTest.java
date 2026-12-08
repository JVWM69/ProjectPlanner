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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BigOPerformanceTest {

    @Test
    void measureGetProjectTreeTimeComplexityAndReportBigO() {
        // Vi tester med stigende datamængder (N = samlet antal elementer i træet)
        int[] itemCounts = {1_000, 2_000, 4_000, 8_000, 16_000, 32_000,1_000000};
        double[] durationsInMillis = new double[itemCounts.length];

        // Opvarmning af JVM (så Just-In-Time compileren ikke forvrænger første måling)
        ProjectService warmupService = createServiceWithSyntheticData(4_000);
        for (int i = 0; i < 40; i++) {
            warmupService.getProjectTree(1);
        }

        System.out.println("\n=======================================================================================");
        System.out.println("                 BIG-O PERFORMANCE REPORT: ProjectService.getProjectTree               ");
        System.out.println("=======================================================================================");
        System.out.printf("%-12s | %-15s | %-15s | %-14s | %-14s%n",
                "N (Items)", "Time (ms)", "Time / N (ns)", "Size Jump", "Time Jump");
        System.out.println("---------------------------------------------------------------------------------------");

        for (int index = 0; index < itemCounts.length; index++) {
            int totalItems = itemCounts[index];
            ProjectService service = createServiceWithSyntheticData(totalItems);

            // Færre gentagelser for kæmpestore datamængder (f.eks. 1.000.000), så testen stadig er hurtig
            int repetitions = totalItems >= 200_000 ? 5 : 25;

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

            String sizeJumpText = "-";
            String timeJumpText = "-";
            if (index > 0) {
                double sizeRatio = (double) itemCounts[index] / itemCounts[index - 1];
                double timeRatio = durationsInMillis[index] / durationsInMillis[index - 1];
                sizeJumpText = String.format("%.2fx", sizeRatio);
                timeJumpText = String.format("%.2fx", timeRatio);
            }

            System.out.printf("%-12d | %-15.3f | %-15.1f | %-14s | %-14s%n",
                    totalItems, averageMillis, nanosPerItem, sizeJumpText, timeJumpText);
        }

        String estimatedBigO = estimateBigONotation(itemCounts, durationsInMillis);

        System.out.println("---------------------------------------------------------------------------------------");
        System.out.println("Estimated Time Complexity : " + estimatedBigO);
        System.out.println("How to read this:");
        System.out.println("  - In O(N) Linear time, 'Time Jump' follows 'Size Jump' (e.g. 31.25x size -> ~31x time)");
        System.out.println("    and 'Time / N (ns)' stays roughly constant even at 1,000,000 items!");
        System.out.println("=======================================================================================\n");

        // Sikrer at koden aldrig bliver kvadratisk O(N^2)
        assertNotEquals("O(N^2) - Quadratic time", estimatedBigO);
    }

    @Test
    void verifyGetProjectTreeExecutesInConstantDatabaseQueriesO1() {
        // Sammenligner dine faktiske SQL-kald med en klassisk "for-loop SQL" (N+1 queries) på tværs af størrelser
        int[] itemCounts = {100, 1_000, 10_000, 100_000};

        System.out.println("\n=======================================================================================");
        System.out.println("            DATABASE QUERY COMPLEXITY REPORT: ProjectService.getProjectTree            ");
        System.out.println("=======================================================================================");
        System.out.printf("%-12s | %-18s | %-22s | %-20s%n",
                "N (Items)", "Your SQL Queries", "Naive For-Loop Queries", "Saved DB Calls");
        System.out.println("---------------------------------------------------------------------------------------");

        for (int totalItems : itemCounts) {
            final int[] queryCounter = {0};

            int subProjectCount = Math.max(1, totalItems / 10);
            int taskCount = Math.max(1, (totalItems * 3) / 10);
            int subTaskCount = Math.max(1, totalItems - subProjectCount - taskCount);
            int userCount = Math.max(5, totalItems / 50);

            ProjectRepository countingRepository = new ProjectRepository(null) {
                @Override
                public Project findProjectById(int projectId) {
                    queryCounter[0]++;
                    return new Project(1, "Project", LocalDate.now(), LocalDate.now());
                }

                @Override
                public List<SubProject> findSubProjects(int projectId) {
                    queryCounter[0]++;
                    List<SubProject> subProjects = new ArrayList<>(subProjectCount);
                    for (int i = 1; i <= subProjectCount; i++) {
                        subProjects.add(new SubProject(i, 1, "SubProject " + i));
                    }
                    return subProjects;
                }

                @Override
                public List<Task> findTasks(int projectId) {
                    queryCounter[0]++;
                    List<Task> tasks = new ArrayList<>(taskCount);
                    for (int i = 1; i <= taskCount; i++) {
                        int assignedUserId = ((i - 1) % userCount) + 1;
                        tasks.add(new Task(i, ((i - 1) % subProjectCount) + 1, "Task " + i, BigDecimal.ONE, assignedUserId, 1));
                    }
                    return tasks;
                }

                @Override
                public List<SubTask> findSubTasks(int projectId) {
                    queryCounter[0]++;
                    List<SubTask> subTasks = new ArrayList<>(subTaskCount);
                    for (int i = 1; i <= subTaskCount; i++) {
                        int assignedUserId = ((i - 1) % userCount) + 1;
                        subTasks.add(new SubTask(i, ((i - 1) % taskCount) + 1, "SubTask " + i, BigDecimal.ONE, assignedUserId, 1));
                    }
                    return subTasks;
                }

                @Override
                public Map<Integer, UserDTO> findAssignedUsersForProject(int projectId) {
                    queryCounter[0]++;
                    return buildSyntheticUsers(userCount);
                }
            };

            ProjectService service = new ProjectService(countingRepository, null);
            Node root = service.getProjectTree(1);
            assertNotNull(root.getChildren().get(0).getChildren().get(0).getAssignedUser());

            // En naiv løsning uden JOINs/batching ville lave:
            // 1 (Project) + 1 (SubProjects) + 1 pr. SubProject + 1 pr. Task + 1 User/Skill-opslag pr. Task og SubTask
            int naiveQueries = 2 + subProjectCount + taskCount + taskCount + subTaskCount;
            int savedCalls = naiveQueries - queryCounter[0];

            System.out.printf("%-12d | %-18d | %-22d | %-20d%n",
                    totalItems, queryCounter[0], naiveQueries, savedCalls);

            assertEquals(5, queryCounter[0]);
        }

        System.out.println("---------------------------------------------------------------------------------------");
        System.out.println("Estimated Database Query Complexity : O(1) - Constant (Always 5 SQL queries incl. UserDTO + Skills)");
        System.out.println("=======================================================================================\n");
    }

    private ProjectService createServiceWithSyntheticData(int totalItems) {
        // Fordel N elementer ud på SubProjects (10%), Tasks (30%) og SubTasks (60%) + tilknyttede UserDTOs med Skills
        int subProjectCount = Math.max(1, totalItems / 10);
        int taskCount = Math.max(1, (totalItems * 3) / 10);
        int subTaskCount = Math.max(1, totalItems - subProjectCount - taskCount);
        int userCount = Math.max(10, totalItems / 100);
        Map<Integer, UserDTO> usersById = buildSyntheticUsers(userCount);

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

            @Override
            public Map<Integer, UserDTO> findAssignedUsersForProject(int projectId) {
                return usersById;
            }
        };

        return new ProjectService(fastInMemoryRepository, null);
    }

    private Map<Integer, UserDTO> buildSyntheticUsers(int userCount) {
        List<Skill> defaultSkills = List.of(new Skill(1, "Java"), new Skill(2, "SQL"));
        Map<Integer, UserDTO> users = new HashMap<>(userCount * 2);
        for (int i = 1; i <= userCount; i++) {
            users.put(i, new UserDTO(
                    i,
                    1,
                    "user" + i,
                    "User " + i,
                    "EMPLOYEE",
                    new BigDecimal("7.40"),
                    defaultSkills
            ));
        }
        return users;
    }

    private String estimateBigONotation(int[] sizes, double[] times) {
        // Beregn eksponenten k i O(N^k) via log(timeRatio) / log(sizeRatio).
        // Det virker uanset hvilke tal du indsætter i itemCounts (også spring fra 32.000 til 1.000.000!)
        double sumExponents = 0.0;
        int count = 0;
        for (int i = 2; i < sizes.length; i++) {
            double sizeRatio = (double) sizes[i] / sizes[i - 1];
            double timeRatio = times[i] / times[i - 1];
            double exponent = Math.log(timeRatio) / Math.log(sizeRatio);
            sumExponents += exponent;
            count++;
        }
        double averageExponent = sumExponents / count;

        // k ~ 0.0 -> O(1)
        // k ~ 1.0 -> O(N)
        // k ~ 2.0 -> O(N^2)
        if (averageExponent < 0.35) {
            return "O(1) / O(log N) - Constant or Logarithmic time";
        } else if (averageExponent < 1.35) {
            return "O(N) - Linear time";
        } else if (averageExponent < 1.65) {
            return "O(N log N) - Log-Linear time";
        } else {
            return "O(N^2) - Quadratic time";
        }
    }
}
