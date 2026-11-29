package projectplanner.Model;

import java.math.BigDecimal;

public record SubTask(int id, int taskId, String title, BigDecimal estimatedHours) implements PlanItem {}
