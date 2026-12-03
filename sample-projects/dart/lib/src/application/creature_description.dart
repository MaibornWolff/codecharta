import '../domain/model/creature.dart';

extension CreatureDescription on Creature {
  String get title => '$name the ${type.name}';
}
