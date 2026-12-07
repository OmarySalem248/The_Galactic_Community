package game.engine.environment;

/**
 * Kinds of environmental object. The type is the key used for searching and for colonist memory
 * ("what trees do I remember?").
 * Rock types for mining go here later.
 */
public enum EnviroType {
    TREE,
    /** A felled tree regrowing. Not cuttable; becomes a TREE again when grown. */
    GROWING_TREE
}
