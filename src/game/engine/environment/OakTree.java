package game.engine.environment;

/** Slow, tough tree: several working days to fell. Numbers are placeholders for balancing. */
public class OakTree extends Tree {
    public OakTree() {
        super("Oak", 3000, 1, 14 * 1440); // 1 wood per chop, 2 weeks to regrow
    }

    @Override
    public Tree regrow() { return new OakTree(); }
}
