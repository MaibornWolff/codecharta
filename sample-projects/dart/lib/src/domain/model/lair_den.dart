part of 'lair.dart';

class Den {
  final int depth;

  Den(this.depth);

  bool hides(Creature creature) => depth > creature.armorClass.value;
}
