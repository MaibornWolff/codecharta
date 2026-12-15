struct Creature {
    struct Kind {}

    let kind: Kind

    func roll() -> Int { 2 }

    func attack() -> Int { roll() }
}
