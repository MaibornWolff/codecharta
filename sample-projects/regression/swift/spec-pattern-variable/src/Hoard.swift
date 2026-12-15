enum Loot {
    case coins(Int)
}

struct Hoard {
    func count(_ loot: Loot, _ all: [Int]) -> Int {
        for creature in all { _ = creature }
        switch loot {
        case let .coins(amount): _ = amount
        }
        do { try check() } catch { _ = error }
        return 0
    }

    func check() throws {}
}
