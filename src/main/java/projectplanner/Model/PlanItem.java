package projectplanner.Model;

import java.math.BigDecimal;
import java.time.LocalDate;

public sealed interface PlanItem permits Project, SubProject, Task, SubTask {
    int id();
    String title();
}

