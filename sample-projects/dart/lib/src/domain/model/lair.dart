import 'creature.dart';

part 'lair_den.dart';

class Lair {
  final List<Den> dens;
  final Creature keeper;

  Lair(this.dens, this.keeper);
}
