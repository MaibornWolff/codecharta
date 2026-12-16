private extension String {
    func muttered() -> String { lowercased() }
}

struct Secret {
    let word = "centaur".muttered()
}
