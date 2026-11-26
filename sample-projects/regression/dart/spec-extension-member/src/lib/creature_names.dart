class Creature {}

extension CreatureNames on Creature {
  String get displayName => 'creature';
}

extension Capitalized on String {
  String capitalize() => this;
}
