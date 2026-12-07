package game.engine.event;

public interface GameEventListener<T> {
    void onEvent(GameEvent<T> event);
}