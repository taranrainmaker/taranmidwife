import 'package:file_picker/file_picker.dart';

import 'document_picker.dart';

/// Implementasi nyata memakai pemilih berkas sistem Android (tanpa izin penyimpanan).
class FilePickerDocumentPicker implements DocumentPicker {
  const FilePickerDocumentPicker();

  @override
  Future<PickedDocument?> pick({required List<String> extensions}) async {
    final result = await FilePicker.platform.pickFiles(
      type: FileType.custom,
      allowedExtensions: extensions,
      withData: true,
    );
    if (result == null || result.files.isEmpty) return null;
    final file = result.files.first;
    final bytes = file.bytes;
    if (bytes == null) return null;
    return PickedDocument(name: file.name, bytes: bytes);
  }
}
