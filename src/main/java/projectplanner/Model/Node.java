package projectplanner.Model;

import projectplanner.dto.UserDTO;

import java.util.ArrayList;
import java.util.List;

public class Node {
    private final PlanItem item;
    private final List<Node> children;
    private final UserDTO assignedUser;

    public Node(PlanItem item) {
        this(item, null);
    }

    public Node(PlanItem item, UserDTO assignedUser) {
        this.item = item;
        this.children = new ArrayList<>();
        this.assignedUser = assignedUser;
    }

    public void addChild(Node child) {
        this.children.add(child);
    }

    public PlanItem getItem() {
        return item;
    }

    public List<Node> getChildren() {
        return children;
    }

    public UserDTO getAssignedUser() {
        return assignedUser;
    }
}
