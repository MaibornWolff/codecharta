import 'speed_type.dart';

class Speed {
  final SpeedType type;
  final int feetPerRound;

  const Speed(this.type, this.feetPerRound);

  static const walkingSpeed = Speed(SpeedType.walking, 30);
}
