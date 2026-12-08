import 'package:taran_core/taran_core.dart';

/// Berkas yang dipilih mitra, sudah dibaca ke memori (maks 5 MB).
class PickedDocument {
  const PickedDocument({required this.name, required this.bytes});
  final String name;
  final List<int> bytes;
}

/// Pemilih berkas dipisah dari plugin agar halaman bisa diuji tanpa platform.
abstract class DocumentPicker {
  /// Mengembalikan null bila pengguna membatalkan.
  Future<PickedDocument?> pick({required List<String> extensions});
}

/// Memeriksa berkas sebelum diunggah; null berarti lolos. Server tetap
/// memeriksa ulang (jenis isi berkas dan ukuran).
String? validateDocument({required String type, required String filename, required int sizeBytes}) {
  final dot = filename.lastIndexOf('.');
  final ext = dot < 0 ? '' : filename.substring(dot + 1).toLowerCase();
  final allowed = partnerDocumentExtensions(type);
  if (!allowed.contains(ext)) {
    return type == 'FACE_PHOTO'
        ? 'Foto wajah harus berformat JPG atau PNG.'
        : 'Format berkas harus JPG, PNG, atau PDF.';
  }
  if (sizeBytes <= 0) return 'Berkas kosong.';
  if (sizeBytes > partnerDocumentMaxBytes) return 'Ukuran berkas maksimal 5 MB.';
  return null;
}

String formatFileSize(int? bytes) {
  if (bytes == null) return '';
  if (bytes < 1024) return '$bytes B';
  if (bytes < 1024 * 1024) return '${(bytes / 1024).toStringAsFixed(0)} KB';
  return '${(bytes / (1024 * 1024)).toStringAsFixed(1)} MB';
}
