struct Encounter {
    func run(speed: Int) -> Int {
        let roll = 4
        return [1].map { dice in dice + speed + roll }.count
    }
}
