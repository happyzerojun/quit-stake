package com.quitstake.challenge;

/** 성장 점수(인정된 금연일 누적)에 따른 단계. */
public enum GrowthStage {
    SEED(0, "씨앗", "🌰"),
    SPROUT(1, "새싹", "🌱"),
    SEEDLING(3, "떡잎", "🌿"),
    SAPLING(7, "묘목", "🪴"),
    TREE(14, "나무", "🌳"),
    FOREST(30, "숲", "🌲🌳🌲");

    private final int minPoints;
    private final String label;
    private final String emoji;

    GrowthStage(int minPoints, String label, String emoji) {
        this.minPoints = minPoints;
        this.label = label;
        this.emoji = emoji;
    }

    public static GrowthStage of(int points) {
        GrowthStage result = SEED;
        for (GrowthStage s : values()) {
            if (points >= s.minPoints) result = s;
        }
        return result;
    }

    /** 다음 단계까지 남은 점수. 마지막 단계면 0. */
    public int pointsToNext(int points) {
        int idx = ordinal();
        if (idx == values().length - 1) return 0;
        return values()[idx + 1].minPoints - points;
    }

    public int getMinPoints() { return minPoints; }
    public String getLabel() { return label; }
    public String getEmoji() { return emoji; }
}
