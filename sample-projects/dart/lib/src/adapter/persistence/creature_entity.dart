import 'package:json_annotation/json_annotation.dart';

part 'creature_entity.g.dart';

@JsonSerializable()
class CreatureEntity {
  final String id;
  final String name;
  final String type;
  final int hitPoints;
  final int armorClass;
  final Map<String, int> speeds;

  CreatureEntity(this.id, this.name, this.type, this.hitPoints, this.armorClass, this.speeds);

  factory CreatureEntity.fromJson(Map<String, dynamic> json) => _$CreatureEntityFromJson(json);

  Map<String, dynamic> toJson() => _$CreatureEntityToJson(this);
}
