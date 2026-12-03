import '../model/creature.dart';
import '../model/creature_id.dart';

abstract interface class Creatures {
  Creature byId(CreatureId id);

  void save(Creature creature);
}
