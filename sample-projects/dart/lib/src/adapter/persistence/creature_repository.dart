import 'creature_entity.dart' as persistence;
import 'repository.dart';
import 'storage_stub.dart' if (dart.library.io) 'storage_io.dart' if (dart.library.js_interop) 'storage_web.dart';

class CreatureRepository extends Repository<persistence.CreatureEntity> {
  final Storage storage = Storage();

  void flush() => storage.write(_rowCount());

  int _rowCount() => find('count') == null ? 0 : 1;
}
