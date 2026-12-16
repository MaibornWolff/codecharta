// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "Cellar",
    targets: [
        .target(name: "Lore"),
        .target(name: "Cellar", dependencies: ["Lore"]),
    ]
)
