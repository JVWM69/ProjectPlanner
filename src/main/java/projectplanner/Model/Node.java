package projectplanner.Model;

import java.util.ArrayList;
import java.util.List;

public class Node {
    private final PlanItem item;
    private final List<Node> children;

    public Node(PlanItem item) {
        this.item = item;
        this.children = new ArrayList<>();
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
}
