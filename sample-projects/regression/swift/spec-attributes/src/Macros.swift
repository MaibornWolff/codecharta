@freestanding(expression)
macro roll(_ sides: Int) -> Int = #externalMacro(module: "DiceMacros", type: "RollMacro")

@attached(member)
macro Tracked() = #externalMacro(module: "DiceMacros", type: "TrackedMacro")
