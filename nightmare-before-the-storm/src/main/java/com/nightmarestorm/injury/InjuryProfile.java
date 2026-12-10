package com.nightmarestorm.injury;

/**
 * What an attack does beyond raw damage. Chances are 0..1; durations in ticks.
 * Creatures and bosses return one of these per attack via {@link InjuryInflictor}.
 */
public record InjuryProfile(float bleedChance, int bleedTicks, float fractureChance, int fractureTicks,
                            float distortChance, int distortTicks, float hexChance, int hexTicks,
                            float severChance, int sealTicks, int staticTicks, int terrorTicks) {
    public static final InjuryProfile NONE = builder().build();

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private float bleedChance, fractureChance, distortChance, hexChance, severChance;
        private int bleedTicks = 160, fractureTicks = 300, distortTicks = 200, hexTicks = 600, sealTicks, staticTicks, terrorTicks;

        public Builder bleed(float chance, int ticks) { bleedChance = chance; bleedTicks = ticks; return this; }
        public Builder fracture(float chance, int ticks) { fractureChance = chance; fractureTicks = ticks; return this; }
        public Builder distort(float chance, int ticks) { distortChance = chance; distortTicks = ticks; return this; }
        public Builder hex(float chance, int ticks) { hexChance = chance; hexTicks = ticks; return this; }
        public Builder sever(float chance) { severChance = chance; return this; }
        public Builder seal(int ticks) { sealTicks = ticks; return this; }
        public Builder stat(int ticks) { staticTicks = ticks; return this; }
        public Builder terror(int ticks) { terrorTicks = ticks; return this; }

        public InjuryProfile build() {
            return new InjuryProfile(bleedChance, bleedTicks, fractureChance, fractureTicks, distortChance, distortTicks,
                    hexChance, hexTicks, severChance, sealTicks, staticTicks, terrorTicks);
        }
    }
}
