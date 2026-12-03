import 'armor_class.dart';
import 'centaur.dart';

// Die Zentaurenhöhle liegt unter dem Verlies. Rüstungsklasse und Trefferpunkte gehören zu jeder Kreatur.
class Zentaurenhoehle {
  final ArmorClass ruestungsklasse;
  final List<Centaur> bewohner;

  Zentaurenhoehle(this.ruestungsklasse, this.bewohner);

  String beschreibe() => 'Größe der Höhle: ${bewohner.length}';
}
