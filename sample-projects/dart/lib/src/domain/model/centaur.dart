import 'creature.dart';
import 'creature_type.dart';
import 'speed.dart';

mixin Galloping {
  int get gallopFeet => 60;
}

class Centaur extends Creature with Galloping {
  Centaur(super.id, super.name, super.hitPoints, super.armorClass, List<Speed> speeds)
      : super(speeds, type: CreatureType.monstrosity);
}
