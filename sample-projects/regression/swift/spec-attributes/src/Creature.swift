@Tracked
struct Creature {
    @NonNegative var hitPoints: Int

    @CellarActor func hide() {}

    @RuleBuilder var rules: [String] { "flee" }

    let initiative = #roll(20)
}
