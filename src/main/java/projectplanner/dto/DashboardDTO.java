package projectplanner.dto;

import java.time.LocalDate;
import java.util.List;

public record DashboardDTO(
        String userDisplayName,
        String userInitials,
        Integer activeProjectId,
        String activeProjectName,
        List<ProjectSummary> projects,
        List<BottleneckCard> bottlenecks,
        String todaysWorkBadge,
        List<WorkCard> todaysWork,
        String backlogBadge,
        List<BacklogCard> sprintBacklog,
        List<MilestoneCard> importantDates
) {
    public record ProjectSummary(int id, String name) {}

    public record BottleneckCard(
            int taskId,
            String title,
            String subtitle,
            String badgeLabel,
            String badgeClass,
            String accentClass
    ) {}

    public record WorkCard(
            int taskId,
            String title,
            String subtitle,
            String badgeLabel,
            String badgeClass
    ) {}

    public record BacklogCard(
            int taskId,
            String title,
            String subtitle,
            String hoursLabel
    ) {}

    public record MilestoneCard(
            String title,
            String description,
            LocalDate date,
            String badgeLabel,
            String badgeClass,
            String dateColorClass
    ) {}

    public static DashboardDTO empty() {
        return new DashboardDTO(
                "Profil",
                "PP",
                null,
                null,
                List.of(),
                List.of(),
                "0 active",
                List.of(),
                "Backlog",
                List.of(),
                List.of()
        );
    }
}
