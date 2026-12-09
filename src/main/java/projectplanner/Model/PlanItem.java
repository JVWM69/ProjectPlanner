package projectplanner.Model;

// We use a sealed interface to make sure we can have all 4 levels of projects in one common object
// we implement id and title as a common denominator this is critical for processing them
// the reason we use sealed is because of something called domain safety that guarantees
// that only the 4 permitted items actually can be stored in a PlanItem it can be thought of
// as a cousin to encapsulation
public sealed interface PlanItem permits Project, SubProject, Task, SubTask {
    int id();
    String title();
}


