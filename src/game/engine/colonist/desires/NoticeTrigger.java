package game.engine.colonist.desires;

/** Moments a {@link Noticer} can react to. Noticers never poll; they run only when one of their triggers fires. */
public enum NoticeTrigger {
    /** Stepped into their own home. */
    ARRIVED_HOME,
    /** They changed what's in their home (e.g. brought furniture back). */
    HOME_CONTENTS_CHANGED,
    /** Remembered a building they didn't know of before. */
    BUILDING_REMEMBERED,
    /** Their wallet's balance changed. */
    WALLET_CHANGED
}
