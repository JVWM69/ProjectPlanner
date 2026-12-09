package projectplanner.Model;

import java.math.BigDecimal;

public record SubTask(
        int id,
        int taskId,
        String title,
        BigDecimal estimatedHours,
        Integer assignedUserId,
        Integer requiredSkillId
) implements PlanItem {

    public SubTask(int id, int taskId, String title, BigDecimal estimatedHours) {
        this(id, taskId, title, estimatedHours, null, null);
    }
}
