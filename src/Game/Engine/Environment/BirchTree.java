package Game.Engine.Environment;

/** Lighter tree: about half an oak's work. Numbers are placeholders for balancing. */
public class BirchTree extends Tree {
    public BirchTree() {
        super("Birch", 1500, 1, 7 * 1440); // 1 wood per chop, 1 week to regrow
    }

    @Override
    public Tree regrow() { return new BirchTree(); }
}
