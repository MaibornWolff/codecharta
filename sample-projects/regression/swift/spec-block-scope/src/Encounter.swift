struct Encounter {
    func run(value: Int?) -> Int {
        do {
            let armor = 1
            _ = armor
        }
        if let bonus = value {
            _ = bonus
        }
        guard let speed = value else { return 0 }
        return armor + bonus + speed
    }
}
