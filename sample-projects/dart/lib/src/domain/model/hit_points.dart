/// Hit points drop when the creature takes damage and recover when it rests in its lair.
class HitPoints {
  // ignore: constant_identifier_names
  static const MAX_HIT_POINTS = 300;

  final int current;
  final int maximum;

  const HitPoints(this.current, this.maximum);

  HitPoints.init(int maximum) : this(maximum, maximum);

  HitPoints takeDamage(int damage) => HitPoints((current - damage).clamp(0, maximum), maximum);
}
