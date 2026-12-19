package com.saedarm.shawlshank;

/** Who you can play. All the numbers that make them different are here. */
enum Grandma {
    DOLORES("Dolores", "Swings a very heavy purse", "Longest reach", 13f, 2.5f, .26f, .36f, 1f, 1f, 0),
    MABEL("Mabel", "Her walker is a weapon", "Jumps higher, swings slower, hits pay more", 13.9f, 2.2f, .26f, .52f, 1f, 1f, 4),
    ROXIE("Roxie", "Roller derby champion, 1974", "Faster, hits last longer, burns energy quicker", 13f, 1.9f, .42f, .46f, 1.07f, 1.12f, 0);

    static final int WHACKS_FOR_MABEL = 40;

    final String title, line, perk;
    final float jump, reach, swing, again, speed, drain, bonus;
    Grandma(String title, String line, String perk, float jump, float reach, float swing, float again, float speed, float drain, float bonus) {
        this.title = title; this.line = line; this.perk = perk; this.jump = jump; this.reach = reach;
        this.swing = swing; this.again = again; this.speed = speed; this.drain = drain; this.bonus = bonus;
    }
    boolean unlocked(int whacks, int bosses) { return this == DOLORES || (this == MABEL ? whacks >= WHACKS_FOR_MABEL : bosses > 0); }
    String howTo(int whacks) {
        return this == MABEL ? "Whack " + WHACKS_FOR_MABEL + " orderlies (" + Math.min(whacks, WHACKS_FOR_MABEL) + " so far)" : "Beat the Activities Director";
    }
}
