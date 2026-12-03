import 'dice.dart';

void block(bool lucky) {
  if (lucky) {
    final dice = 1;
    print(dice);
  }
  print(dice);
}

void nested(bool lucky) {
  final guard = 1;
  if (lucky) {
    print(guard);
  }
}

void loop(List<int> rolls) {
  for (final roll in rolls) {
    print(roll);
  }
  print(roll);
}

void caught() {
  try {
    print(0);
  } catch (error) {
    print(error);
  }
  print(error);
}

void closure(List<int> rolls) {
  rolls.forEach((luck) => print(luck));
  print(luck);
}

void ifCase(Object value) {
  if (value case int fate) {
    print(fate);
  }
  print(fate);
}

void switchCase(Object value) {
  switch (value) {
    case int speed:
      print(speed);
  }
  print(speed);
}

void localFunction() {
  int twice(int hero) => hero * 2;
  print(twice(hero));
}
