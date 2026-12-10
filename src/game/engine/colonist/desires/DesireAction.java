package game.engine.colonist.desires;

/**
 * An action going after a desire. It ends like recreation (tired, or work is due), but only once it
 * can be put down, e.g. not while carrying something they've paid for.
 */
public interface DesireAction {
    boolean canStopNow();
}
