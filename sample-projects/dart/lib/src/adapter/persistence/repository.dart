abstract class Repository<T> {
  final Map<String, T> _rows = {};

  T? find(String key) => _rows[key];

  void store(String key, T row) => _rows[key] = row;
}
