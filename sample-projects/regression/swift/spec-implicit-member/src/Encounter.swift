struct Encounter {
    func fly(_ move: (SpeedType) -> Void) {
        move(.flying)
    }

    func points(_ creature: Monster) -> Int {
        creature.hitPoints()
    }
}

struct Monster {
    func hitPoints() -> Int { 2 }
}
