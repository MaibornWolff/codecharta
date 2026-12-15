// swift-tools-version:5.9
import PackageDescription

let package = Package(
    name: "Cellar",
    targets: [
        .target(name: "Cellar"),
        .target(name: "Kit", dependencies: ["Cellar"]),
        .target(name: "Tavern", dependencies: ["Kit"]),
    ]
)
