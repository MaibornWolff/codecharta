extension String {
    struct Style {
        let weight: Weight
    }

    func styled(_ style: Style) -> String { self }
}
