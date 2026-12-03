import 'creature_id.dart';

class NoSuchCreatureException implements Exception {
  final CreatureId id;

  NoSuchCreatureException(this.id);

  @override
  String toString() => 'No such creature in the dungeon: ${id.value}';
}
