package projectplanner.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import projectplanner.Repository.DashboardRepository;
import projectplanner.Repository.DashboardRepository.ProjectRow;
import projectplanner.Repository.DashboardRepository.SubProjectRow;
import projectplanner.Repository.DashboardRepository.TaskRow;
import projectplanner.Repository.DashboardRepository.UserSummaryRow;
import projectplanner.dto.DashboardDTO;
import projectplanner.dto.DashboardDTO.BacklogCard;
import projectplanner.dto.DashboardDTO.BottleneckCard;
import projectplanner.dto.DashboardDTO.MilestoneCard;
import projectplanner.dto.DashboardDTO.ProjectSummary;
import projectplanner.dto.DashboardDTO.WorkCard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class DashboardService {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM");

    private final DashboardRepository dashboardRepository;

    public DashboardService(DashboardRepository dashboardRepository) {
        this.dashboardRepository = dashboardRepository;
    }

    public DashboardDTO getDashboard(HttpSession session, Integer requestedProjectId) {
        return getDashboard(session, requestedProjectId, LocalDate.now());
    }

    public DashboardDTO getDashboard(HttpSession session, Integer requestedProjectId, LocalDate today) {
        Object orgObj = session.getAttribute("organization_id");
        if (!(orgObj instanceof Integer organizationId)) {
            return DashboardDTO.empty();
        }

        Integer userId = session.getAttribute("user_id") instanceof Integer id ? id : null;
        UserSummaryRow user = userId != null
                ? dashboardRepository.findUserByIdAndOrg(userId, organizationId)
                : null;

        String displayName = user != null && notBlank(user.fullName()) ? user.fullName() : "Profil";
        String initials = buildInitials(user != null ? user.fullName() : (String) session.getAttribute("organization_name"));

        List<ProjectRow> projects = dashboardRepository.findProjectsByOrg(organizationId);
        List<ProjectSummary> projectSummaries = projects.stream()
                .map(p -> new ProjectSummary(p.id(), p.name()))
                .toList();

        if (projects.isEmpty()) {
            return new DashboardDTO(
                    displayName,
                    initials,
                    null,
                    null,
                    projectSummaries,
                    List.of(),
                    "0 active",
                    List.of(),
                    "Backlog",
                    List.of(),
                    List.of()
            );
        }

        ProjectRow activeProject = selectActiveProject(projects, requestedProjectId);
        List<SubProjectRow> subProjects = dashboardRepository.findSubProjectsByProject(activeProject.id());
        List<TaskRow> tasks = dashboardRepository.findTasksByProject(activeProject.id());

        List<BottleneckCard> bottlenecks = buildBottlenecks(tasks, today);
        List<WorkCard> todaysWork = buildTodaysWork(tasks, userId, today);
        String todaysWorkBadge = tasks.stream().anyMatch(t -> "IN_PROGRESS".equals(t.status()))
                ? "Active"
                : todaysWork.size() + " tasks";

        SubProjectRow activeSprint = selectTargetSubProject(subProjects);
        String backlogBadge = activeSprint != null ? activeSprint.name() : "Backlog";
        List<BacklogCard> sprintBacklog = buildSprintBacklog(tasks, activeSprint);

        List<MilestoneCard> importantDates = buildImportantDates(activeProject, subProjects);

        return new DashboardDTO(
                displayName,
                initials,
                activeProject.id(),
                activeProject.name(),
                projectSummaries,
                bottlenecks,
                todaysWorkBadge,
                todaysWork,
                backlogBadge,
                sprintBacklog,
                importantDates
        );
    }

    private ProjectRow selectActiveProject(List<ProjectRow> projects, Integer requestedProjectId) {
        if (requestedProjectId != null) {
            for (ProjectRow project : projects) {
                if (project.id() == requestedProjectId) {
                    return project;
                }
            }
        }
        return projects.get(0);
    }

    private SubProjectRow selectTargetSubProject(List<SubProjectRow> subProjects) {
        return subProjects.stream()
                .filter(sp -> "IN_PROGRESS".equals(sp.status()))
                .findFirst()
                .or(() -> subProjects.stream()
                        .filter(sp -> "NOT_STARTED".equals(sp.status()))
                        .findFirst())
                .orElse(subProjects.isEmpty() ? null : subProjects.get(0));
    }

    private List<BottleneckCard> buildBottlenecks(List<TaskRow> tasks, LocalDate today) {
        record ScoredBottleneck(int severityRank, BottleneckCard card) {}

        List<ScoredBottleneck> scored = new ArrayList<>();
        for (TaskRow task : tasks) {
            if ("COMPLETED".equals(task.status())) {
                continue;
            }
            BigDecimal est = task.estimatedHours() != null ? task.estimatedHours() : BigDecimal.ZERO;
            BigDecimal act = task.actualHours() != null ? task.actualHours() : BigDecimal.ZERO;
            BigDecimal variance = act.subtract(est);
            long overdueDays = task.endDate() != null ? ChronoUnit.DAYS.between(task.endDate(), today) : -999;

            boolean overHours = est.compareTo(BigDecimal.ZERO) > 0 && variance.compareTo(BigDecimal.ZERO) > 0;
            boolean overdueOrDueSoon = overdueDays >= -2;

            if (!overHours && !overdueOrDueSoon) {
                continue;
            }

            int rank;
            String badgeLabel;
            String badgeClass;
            String accentClass;

            boolean severelyOverHours = est.compareTo(BigDecimal.ZERO) > 0
                    && act.compareTo(est.multiply(new BigDecimal("1.5"))) >= 0;
            boolean moderatelyOverHours = est.compareTo(BigDecimal.ZERO) > 0
                    && act.compareTo(est.multiply(new BigDecimal("1.2"))) >= 0;

            if (overdueDays > 3 || severelyOverHours) {
                rank = 0;
                badgeLabel = "Very behind";
                badgeClass = "bg-danger-subtle text-danger-emphasis";
                accentClass = "status-very-behind";
            } else if (overdueDays >= 1 || moderatelyOverHours) {
                rank = 1;
                badgeLabel = "Behind";
                badgeClass = "bg-warning-subtle text-warning-emphasis";
                accentClass = "status-behind";
            } else {
                rank = 2;
                badgeLabel = "Slightly behind";
                badgeClass = "bg-success-subtle text-success-emphasis";
                accentClass = "status-slightly-behind";
            }

            String baseContext = notBlank(task.description()) ? task.description() : task.subProjectName();
            String detail;
            if (overHours) {
                detail = "+" + formatHours(variance) + "h variance";
            } else if (overdueDays > 0) {
                detail = overdueDays + "d overdue";
            } else if (task.endDate() != null) {
                detail = "Due " + task.endDate().format(SHORT_DATE);
            } else {
                detail = "Needs attention";
            }

            String subtitle = notBlank(baseContext) ? baseContext + " · " + detail : detail;
            scored.add(new ScoredBottleneck(
                    rank,
                    new BottleneckCard(task.id(), task.title(), subtitle, badgeLabel, badgeClass, accentClass)
            ));
        }

        scored.sort(Comparator.comparingInt(ScoredBottleneck::severityRank));
        return scored.stream().map(ScoredBottleneck::card).toList();
    }

    private List<WorkCard> buildTodaysWork(List<TaskRow> tasks, Integer userId, LocalDate today) {
        // prefer tasks assigned to the logged-in user; fall back to project's active tasks for today
        List<TaskRow> userTasks = userId == null ? List.of() : tasks.stream()
                .filter(t -> userId.equals(t.assignedUserId()))
                .toList();

        List<TaskRow> source = !userTasks.isEmpty() ? userTasks : tasks.stream()
                .filter(t -> "IN_PROGRESS".equals(t.status())
                        || (t.startDate() != null && t.endDate() != null
                        && !t.startDate().isAfter(today) && !t.endDate().isBefore(today)))
                .toList();

        return source.stream()
                .sorted(Comparator.comparingInt(t -> switch (t.status()) {
                    case "IN_PROGRESS" -> 0;
                    case "NOT_STARTED" -> 1;
                    default -> 2;
                }))
                .map(t -> new WorkCard(
                        t.id(),
                        t.title(),
                        buildSubtitle(t),
                        formatStatusLabel(t.status()),
                        "NOT_STARTED".equals(t.status()) ? "badge-soft-neutral" : "badge-soft-indigo"
                ))
                .toList();
    }

    private List<BacklogCard> buildSprintBacklog(List<TaskRow> tasks, SubProjectRow targetSubProject) {
        List<TaskRow> notStarted = tasks.stream()
                .filter(t -> "NOT_STARTED".equals(t.status()))
                .toList();

        if (targetSubProject != null) {
            List<TaskRow> inTargetSprint = notStarted.stream()
                    .filter(t -> t.subProjectId() == targetSubProject.id())
                    .toList();
            if (!inTargetSprint.isEmpty()) {
                notStarted = inTargetSprint;
            }
        }

        return notStarted.stream()
                .map(t -> new BacklogCard(
                        t.id(),
                        t.title(),
                        buildSubtitle(t),
                        formatHours(t.estimatedHours()) + "h"
                ))
                .toList();
    }

    private List<MilestoneCard> buildImportantDates(ProjectRow project, List<SubProjectRow> subProjects) {
        List<MilestoneCard> milestones = new ArrayList<>();

        for (SubProjectRow sp : subProjects) {
            if ("COMPLETED".equals(sp.status())) {
                continue;
            }
            if ("IN_PROGRESS".equals(sp.status()) && sp.endDate() != null) {
                milestones.add(new MilestoneCard(
                        sp.name(),
                        notBlank(sp.description()) ? sp.description() : "Active phase deadline",
                        sp.endDate(),
                        "Critical deadline",
                        "bg-danger-subtle text-danger-emphasis",
                        "text-danger"
                ));
            } else if ("NOT_STARTED".equals(sp.status()) && sp.startDate() != null) {
                milestones.add(new MilestoneCard(
                        sp.name(),
                        notBlank(sp.description()) ? sp.description() : "Upcoming phase kickoff",
                        sp.startDate(),
                        "Upcoming sprint",
                        "badge-soft-indigo",
                        "text-indigo"
                ));
            }
        }

        if (project.endDate() != null) {
            milestones.add(new MilestoneCard(
                    project.name(),
                    notBlank(project.description()) ? project.description() : "Final project delivery",
                    project.endDate(),
                    "Milestone",
                    "bg-success-subtle text-success-emphasis",
                    "text-success"
            ));
        }

        milestones.sort(Comparator.comparing(MilestoneCard::date));
        return milestones;
    }

    private String buildSubtitle(TaskRow task) {
        if (notBlank(task.description())) {
            return task.description();
        }
        if (notBlank(task.assignedUserName())) {
            return task.subProjectName() + " · " + task.assignedUserName();
        }
        return task.subProjectName();
    }

    private String formatStatusLabel(String status) {
        if (status == null) return "Planned";
        return switch (status) {
            case "IN_PROGRESS" -> "In Progress";
            case "COMPLETED" -> "Completed";
            case "NOT_STARTED" -> "Not Started";
            default -> status;
        };
    }

    private String formatHours(BigDecimal hours) {
        if (hours == null) return "0";
        return hours.stripTrailingZeros().toPlainString();
    }

    private String buildInitials(String name) {
        if (!notBlank(name)) {
            return "PP";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
        }
        String single = parts[0];
        return single.substring(0, Math.min(2, single.length())).toUpperCase();
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
