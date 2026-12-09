package projectplanner.Model;

public record SubProject(int id, int projectId, String title) implements PlanItem {}
