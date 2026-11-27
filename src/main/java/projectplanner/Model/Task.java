package projectplanner.Model;

import java.math.BigDecimal;

public record Task(int id, int subProjectId, String title, BigDecimal estimatedHours) implements PlanItem {}
