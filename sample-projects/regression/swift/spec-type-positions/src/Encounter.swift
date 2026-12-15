struct Encounter {
    func run(_ all: [CreatureId: Creature], lair: Lair<Speed>?) throws(DiceError) -> some Fightable {
        let hit = \Creature.hitPoints
        _ = hit
        let anyone: any Fightable & Wanderer
        _ = all.values.first { creature in creature is Centaur }
        throw DiceError.broken
    }
}
