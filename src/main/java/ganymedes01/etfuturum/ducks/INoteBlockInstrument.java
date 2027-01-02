package ganymedes01.etfuturum.ducks;

/** Implemented by the note block's tile entity. */
public interface INoteBlockInstrument {

    /** Looks at the block below again. True if that changed the instrument. */
    boolean etfu$updateInstrument();
}
