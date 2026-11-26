import 'model.dart';

int score(List<(int, int)> rolls) {
  var (dice, bonus) = rolls.first;
  for (final (speed, _) in rolls) {
    dice += speed;
  }
  return dice + bonus + limit;
}
