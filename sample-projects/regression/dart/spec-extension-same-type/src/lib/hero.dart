extension on String {
  String get shout => this;
}

extension on String {
  String get whisper => this;
}

class Hero {
  String greet(String name) => name.shout;
}
