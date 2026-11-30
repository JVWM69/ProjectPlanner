package projectplanner.Model;

public sealed interface PlanItem permits Project, SubProject, Task, SubTask {
    int id();
    String title();
}


