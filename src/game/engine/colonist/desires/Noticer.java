package game.engine.colonist.desires;

import game.engine.colonist.ActionManager;
import game.engine.time.GameTime;

import java.util.Set;

/**
 * Notices a kind of want from what a Utopian perceives, and notes it as a {@link Desire}. Runs on
 * that Utopian's thread, only when one of its {@link #triggers()} fires. Shared between Utopians,
 * so keep it stateless.
 */
public interface Noticer {

    Set<NoticeTrigger> triggers();

    void notice(ActionManager am, DesireSet desires, GameTime time);
}
