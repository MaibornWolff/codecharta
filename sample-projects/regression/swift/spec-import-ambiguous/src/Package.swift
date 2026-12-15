// swift-tools-version:5.9
import PackageDescription

let package = Package(
    name: "Cellar",
    targets: [
        .target(name: "Cellar"),
        .target(name: "Attic"),
        .target(name: "Tavern", dependencies: ["Cellar", "Attic"]),
    ]
)
