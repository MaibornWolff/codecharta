// swift-tools-version:5.9
import PackageDescription

let package = Package(
    name: "Cellar",
    targets: [
        .target(name: "cellar-core"),
        .target(name: "Tavern", dependencies: ["cellar-core"]),
    ]
)
