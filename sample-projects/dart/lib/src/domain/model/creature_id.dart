import 'package:uuid/uuid.dart';

extension type const CreatureId(String value) {
  factory CreatureId.random() => CreatureId(const Uuid().v4());
}
