package projectplanner.Model;

import java.math.BigDecimal;

public record Task(
        int id,
        int subProjectId,
        String title,
        BigDecimal estimatedHours,
        Integer assignedUserId,
        Integer requiredSkillId
) implements PlanItem {

    public Task(int id, int subProjectId, String title, BigDecimal estimatedHours) {
        this(id, subProjectId, title, estimatedHours, null, null);
    }
}
