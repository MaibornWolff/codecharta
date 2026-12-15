struct Box<Speed> {
    let item: Speed
}

func unbox<Speed>(_ value: Speed) -> Speed { value }
