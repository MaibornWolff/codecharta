import 'package:flutter/material.dart';

import '../../domain/model/speed.dart';

class SpeedBadge extends StatelessWidget {
  final Speed speed;

  const SpeedBadge({super.key, required this.speed});

  @override
  Widget build(BuildContext context) => Chip(label: Text('${speed.type.name} ${speed.feetPerRound} ft'));
}
