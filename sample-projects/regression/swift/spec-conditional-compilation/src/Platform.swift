#if os(iOS)
struct Platform {
    let screen: Screen
}
#else
struct Platform {
    let terminal: Terminal
}
#endif
