import 'names.dart';

extension on String {
  String get shout => this;
}

class Hero {
  String greet(String name) => name.shout + name.whisper;
}
