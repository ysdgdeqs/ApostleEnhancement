//牢使徒的阶段

package com.YSDGDEQS.apostleenhancement.entity;

import net.minecraft.network.chat.Component;

public enum AEApostlePhase {
    FAMINE(7),        // 天启饥荒
    BLACK_ANGEL(4),   // 黑天使之影
    SCORPION(2),      // 毒蝎之尾
    TERRIBLE(9),      // 可怖之物
    DARK(3),          // 漆黑暗影
    PYRE(6),          // 爆燃领主
    GLORIOUS(10),     // 荣耀之名
    WITCH_KING(5),    // 女巫之王
    ABHORRENT(1),     // 憎恶本质
    WINTER(8),        // 冷酷寒冬
    ATROCIOUS(11),    // 十恶不赦
    REBORN(0);        // 不灭重生

    private final int titleId;

    AEApostlePhase(int titleId) {
        this.titleId = titleId;
    }

    public int titleId() {
        return this.titleId;
    }

    public int index() {
        return this.ordinal() + 1;
    }

    public boolean isLast() {
        return this == REBORN;
    }

    public AEApostlePhase next() {
        return this.ordinal() + 1 < values().length ? values()[this.ordinal() + 1] : this;
    }

    public Component title() {
        return Component.translatable("title.goety." + this.titleId);
    }

    public static AEApostlePhase byIndex(int index) {
        int i = index - 1;
        return i >= 0 && i < values().length ? values()[i] : FAMINE;
    }
}