// swift-tools-version:5.9
import PackageDescription

let package = Package(
    name: "Cellar",
    targets: [
        .target(name: "Cellar"),
        .testTarget(name: "CellarTests", dependencies: ["Cellar"]),
    ]
)
