package com.saedarm.shawlshank;

/**
 * The hand-made rooftop pieces. Gaps and roofs are measured in SECONDS of running, not metres,
 * so a gap needs the same timing at any speed. Heights are in metres.
 */
final class Chunks {
    /** One gap and the roof after it. A billboard (if any) hangs over the gap. */
    static final class Seg {
        final float gap, rise, roof, boardAt, boardLen;
        Seg(float gap, float rise, float roof, float boardAt, float boardLen) {
            this.gap = gap; this.rise = rise; this.roof = roof; this.boardAt = boardAt; this.boardLen = boardLen;
        }
    }
    static final class Chunk {
        final String name; final float from; final Seg[] segs;
        Chunk(String name, float from, Seg... segs) { this.name = name; this.from = from; this.segs = segs; }
        float rise() { float r = 0; for (Seg s : segs) r += s.rise; return r; }
    }

    private static Seg s(double gap, double rise, double roof) { return new Seg((float) gap, (float) rise, (float) roof, 0, 0); }
    private static Seg b(double gap, double rise, double roof, double at, double len) {
        return new Seg((float) gap, (float) rise, (float) roof, (float) at, (float) len);
    }

    /** Every run opens with these: a tap, a hold, a double jump, a billboard. */
    static final Chunk[] OPENING = {
        new Chunk("open hop", 0, s(.36, 0, 1.6)),
        new Chunk("open long", 0, s(.64, 0, 1.6)),
        new Chunk("open double", 0, s(.98, 0, 1.6)),
        new Chunk("open billboard", 0, b(1.6, 0, 1.6, .30, 1.1)),
    };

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
    };
    private Chunks() {}
}
