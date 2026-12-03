import '../../application/application.dart';
import '../../domain/model/creature.dart';
import '../../domain/model/creature_id.dart';
import '../../domain/model/no_such_creature_exception.dart';
import '../../domain/service/creatures.dart';
import 'creature_repository.dart';

class PersistedCreatures implements Creatures {
  final CreatureRepository repository;

  PersistedCreatures(this.repository);

  @override
  Creature byId(CreatureId id) {
    final entity = repository.find(id.value);
    if (entity == null) {
      throw NoSuchCreatureException(id);
    }
    return CreatureUtil.toCreature(entity);
  }

  @override
  void save(Creature creature) => repository.store(creature.id.value, CreatureUtil.toEntity(creature));
}
