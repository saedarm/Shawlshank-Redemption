package com.saedarm.shawlshank;

/**
 * The hand-made rooftop pieces. Gaps, roofs and foe positions are measured in SECONDS of running, not metres,
 * so a gap needs the same timing at any speed. Heights are in metres.
 */
final class Chunks {
    static final int ORDERLY = 0, CART = 1;

    /** One gap and the roof after it. A billboard (if any) hangs over the gap. Foes are kind, seconds onto the roof, ... */
    static final class Seg {
        final float gap, rise, roof, boardAt, boardLen;
        final double[] foes;
        Seg(double gap, double rise, double roof, double boardAt, double boardLen, double... foes) {
            this.gap = (float) gap; this.rise = (float) rise; this.roof = (float) roof;
            this.boardAt = (float) boardAt; this.boardLen = (float) boardLen; this.foes = foes;
        }
    }
    static final class Chunk {
        final String name; final float from; final Seg[] segs;
        Chunk(String name, float from, Seg... segs) { this.name = name; this.from = from; this.segs = segs; }
        float rise() { float r = 0; for (Seg s : segs) r += s.rise; return r; }
    }

    private static Seg s(double gap, double rise, double roof, double... foes) { return new Seg(gap, rise, roof, 0, 0, foes); }
    private static Seg b(double gap, double rise, double roof, double at, double len) { return new Seg(gap, rise, roof, at, len); }

    /** The first run opens with these, one new thing at a time. View.HINTS has the words. */
    static final Chunk[] LESSONS = {
        new Chunk("learn hop", 0, s(.36, 0, 1.6)),
        new Chunk("learn long", 0, s(.64, 0, 1.6)),
        new Chunk("learn double", 0, s(.98, 0, 1.6)),
        new Chunk("learn billboard", 0, b(1.6, 0, 1.6, .30, 1.1)),
        new Chunk("learn orderly", 0, s(.36, 0, 2.6, ORDERLY, 1.7)),
        new Chunk("learn cart", 0, s(.36, 0, 2.9, CART, 1.7)),
    };
    static final Chunk[] WARM_UP = {new Chunk("warm up", 0, s(.38, 0, 1.4))};

    /** name, metres into the run before it can appear, pieces */
    static final Chunk[] ALL = {
        new Chunk("hop", 0, s(.40, 0, 1.3)),
        new Chunk("hop down", 0, s(.48, -1.2, 1.2)),
        new Chunk("step up", 0, s(.34, 1.1, 1.2)),
        new Chunk("two hops", 0, s(.38, 0, .9), s(.42, .5, 1.2)),
        new Chunk("long", 100, s(.66, 0, 1.2)),
        new Chunk("long up", 100, s(.56, 1.2, 1.2)),
        new Chunk("big drop", 100, s(.80, -3, 1.2)),
        new Chunk("billboard", 100, b(1.6, 0, 1.2, .30, 1.1)),
        new Chunk("double", 350, s(1.02, 0, 1.2)),
        new Chunk("climb", 350, s(.62, 2.8, 1.1)),
        new Chunk("stairs", 350, s(.28, 1.2, .65), s(.28, 1.2, .65), s(.28, 1.2, 1.1)),
        new Chunk("down stairs", 350, s(.42, -1.5, .6), s(.42, -1.5, .6), s(.42, -1.5, 1.1)),
        new Chunk("long billboard", 350, b(2.3, 0, 1.1, .30, 1.8)),
        new Chunk("billboard up", 700, b(1.7, 1.8, 1.1, .32, 1.15)),
        new Chunk("skinny roofs", 700, s(.50, 0, .5), s(.50, 0, .5), s(.50, 0, 1.1)),
        new Chunk("double up", 700, s(1.02, 1.3, 1.1)),
        new Chunk("billboard then long", 700, b(1.6, 0, .7, .30, 1.1), s(.64, 0, 1.1)),
        // foes
        new Chunk("orderly", 0, s(.40, 0, 1.9, ORDERLY, 1.0)),
        new Chunk("orderly below", 0, s(.48, -1.2, 1.9, ORDERLY, 1.0)),
        new Chunk("cart", 100, s(.38, 0, 2.3, CART, 1.0)),
        new Chunk("two orderlies", 250, s(.40, 0, 2.6, ORDERLY, .9, ORDERLY, 1.6)),
        new Chunk("long then orderly", 350, s(.64, 0, 2.0, ORDERLY, 1.0)),
        new Chunk("orderly then cart", 450, s(.40, 0, 3.1, ORDERLY, .9, CART, 1.9)),
        new Chunk("cart then orderly", 700, s(.40, 0, 3.1, CART, 1.0, ORDERLY, 2.0)),
        new Chunk("shift change", 1000, s(.50, 0, 3.5, ORDERLY, .8, ORDERLY, 1.4, CART, 2.4)),
    };
    static final int FIRST_FOE_CHUNK = 17;
    private Chunks() {}
}
