library sample;

import 'dart:async';
import 'package:sample/util.dart' as util show format;
export 'src/status.dart';
part 'sample_part.dart';

/// Maximum number of retries.
const int MAX_RETRIES = 3;

/* Status of a task,
   from pending to completed. */
enum Status { pending, active, completed }

typedef Transform = String Function(String value);

mixin Logging {
  void log(String message) => print(message);
}

abstract class Repository<T> {
  Future<T?> find(String id);
}

/**
 * A sample service.
 */
class Sample extends Object with Logging implements Comparable<Sample> {
  final String name;
  int _count = 0;

  Sample(this.name);

  Sample.named(String prefix, {int count = 0}) : name = '$prefix-sample' {
    _count = count;
  }

  int get count => _count;

  set count(int value) {
    if (value < 0) throw ArgumentError('negative');
    _count = value;
  }

  String calculate(int a, int b, int c, int d, int e) {
    if (a > b && c > d || e == 0) {
      return 'first';
    } else if (a == b) {
      return 'second';
    }
    for (var i = 0; i < a; i++) {
      // Retry until done
      _count++;
    }
    while (b > 0) {
      b--;
    }
    final label = switch (c) {
      1 => 'one',
      2 => 'two',
      _ => 'many',
    };
    return a > 0 ? label : name ?? 'none';
  }

  Future<String> load(String id) async {
    try {
      return await Future.value(id);
    } on FormatException catch (error) {
      log('$error');
      return '';
    } finally {
      _count = 0;
    }
  }

  String chainedCall() => name.trim().toLowerCase().split(' ').join('-').toUpperCase();

  List<String> transform(List<String> values) {
    final result = values.where((value) => value.isNotEmpty).map((value) {
      if (value.length > 3) return value.substring(0, 3);
      return value;
    }).toList();
    return [for (final value in result) if (value != '') util.format(value)];
  }

  @override
  int compareTo(Sample other) => name.compareTo(other.name);
}

extension SampleText on Sample {
  String describe() => 'Sample $name with ${count} items';
}

int addSuffix(int value) => value + 1;
