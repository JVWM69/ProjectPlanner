package projectplanner.service;

import org.springframework.stereotype.Service;
import projectplanner.Model.Node;
import projectplanner.Model.Project;
import projectplanner.Model.SubTask;
import projectplanner.Model.Task;
import projectplanner.dto.UserDTO;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Service
public class TimeCalculationService {

    public BigDecimal calcTotalHours(Node node) {
        if (node == null) return BigDecimal.ZERO;
        // we only count hours on nodes with no children so we don't accidentally count both a task and its subtasks twice
        if (node.getChildren().isEmpty()) {
            if (node.getItem() instanceof Task t && t.estimatedHours() != null) return t.estimatedHours();
            if (node.getItem() instanceof SubTask st && st.estimatedHours() != null) return st.estimatedHours();
            return BigDecimal.ZERO;
        }
        // if the node has children we go deeper into the tree and add all their hours together
        return node.getChildren().stream()
                .map(this::calcTotalHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public double calcDailyHours(Node projectRoot) {
        if (projectRoot == null || !(projectRoot.getItem() instanceof Project project)) return 0.0;

        long days = countWeekdays(project.startDate(), project.endDate());
        // we use max(1, ...) so if nobody is assigned yet we still divide by 1 instead of crashing with divide by 0
        int people = Math.max(1, calcDailyHoursPerUser(projectRoot).size());

        // our main formula totalHours / (people * workdays)
        return calcTotalHours(projectRoot).doubleValue() / (people * days);
    }

    public Map<UserDTO, Double> calcDailyHoursPerUser(Node projectRoot) {
        if (projectRoot == null || !(projectRoot.getItem() instanceof Project project)) return Map.of();

        long days = countWeekdays(project.startDate(), project.endDate());
        Map<UserDTO, Double> dailyByUser = new HashMap<>();
        // first we collect all total hours per person across every task they are on
        collectUserHours(projectRoot, dailyByUser, null);
        // then we divide each persons total hours by workdays to get what they need to do per day
        dailyByUser.replaceAll((user, totalHours) -> totalHours / days);
        return dailyByUser;
    }

    public long getProjectWeekdays(Node projectRoot) {
        if (projectRoot == null || !(projectRoot.getItem() instanceof Project project)) return 1;
        return countWeekdays(project.startDate(), project.endDate());
    }

    private void collectUserHours(Node node, Map<UserDTO, Double> hoursByUser, UserDTO inheritedUser) {
        // if a subtask doesn't have its own user assigned it just inherits the user from its parent task
        UserDTO activeUser = node.getAssignedUser() != null ? node.getAssignedUser() : inheritedUser;
        if (node.getChildren().isEmpty() && activeUser != null) {
            double hours = calcTotalHours(node).doubleValue();
            if (hours > 0) {
                // merge adds the hours on top if the user is already in the map from another task
                hoursByUser.merge(activeUser, hours, Double::sum);
            }
        }
        node.getChildren().forEach(child -> collectUserHours(child, hoursByUser, activeUser));
    }

    private long countWeekdays(LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start)) return 1;

        // we do plusDays(1) so the end date itself is included and then filter out saturday and sunday
        long weekdays = start.datesUntil(end.plusDays(1))
                .filter(d -> d.getDayOfWeek() != DayOfWeek.SATURDAY
                        && d.getDayOfWeek() != DayOfWeek.SUNDAY)
                .count();

        return Math.max(1, weekdays);
    }
}