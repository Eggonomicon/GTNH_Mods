package com.valier.tweaks.pipe;

/** Item pipes and fluid pipes: the same blocks, network and faces, moving different things. */
public enum PipeKind {

    ITEM("item"),
    FLUID("fluid"),
    /** 2.8.0: Essentia Tubes (Thaumcraft essentia, by aspect). */
    ESSENTIA("essentia");

    public final String word;

    PipeKind(String word) {
        this.word = word;
    }
}
