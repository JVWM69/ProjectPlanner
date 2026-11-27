package projectplanner.Model;

import java.time.LocalDate;

public record Project(int id, String title, LocalDate startDate, LocalDate endDate) implements PlanItem {}
