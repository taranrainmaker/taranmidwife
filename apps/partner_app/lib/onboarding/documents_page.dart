import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:taran_core/taran_core.dart';

import 'document_picker.dart';

/// Unggah empat dokumen verifikasi: SIP, STR, identitas, foto wajah.
class DocumentsPage extends StatefulWidget {
  const DocumentsPage({super.key, required this.profile});
  final PartnerProfileData profile;

  @override
  State<DocumentsPage> createState() => _DocumentsPageState();
}

class _DocumentsPageState extends State<DocumentsPage> {
  late PartnerProfileData _profile = widget.profile;
  String? _busyType;
  String? _error;

  Future<void> _upload(String type) async {
    setState(() => _error = null);
    final picker = context.read<DocumentPicker>();
    final api = context.read<PartnerApi>();
    PickedDocument? file;
    try {
      file = await picker.pick(extensions: partnerDocumentExtensions(type));
    } catch (_) {
      if (mounted) setState(() => _error = 'Tidak dapat membuka pemilih berkas.');
      return;
    }
    if (file == null) return;
    final invalid = validateDocument(type: type, filename: file.name, sizeBytes: file.bytes.length);
    if (invalid != null) {
      setState(() => _error = invalid);
      return;
    }
    setState(() => _busyType = type);
    try {
      await api.uploadDocument(type: type, bytes: file.bytes, filename: file.name);
      final fresh = await api.profile();
      if (mounted) setState(() => _profile = fresh);
    } on ApiException catch (e) {
      if (mounted) setState(() => _error = e.displayMessage);
    } finally {
      if (mounted) setState(() => _busyType = null);
    }
  }

  @override
  Widget build(BuildContext context) {
    final uploaded = {for (final d in _profile.documents) d.type: d};
    return Scaffold(
      appBar: AppBar(title: const Text('Dokumen verifikasi')),
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            const Text(
              'Unggah foto jelas atau PDF (maks 5 MB). Foto wajah hanya JPG atau PNG. '
              'Dokumen hanya dilihat tim verifikasi.',
            ),
            if (!_profile.editable)
              const Padding(
                padding: EdgeInsets.only(top: 8),
                child: Text('Dokumen tidak dapat diubah pada status ini.'),
              ),
            const SizedBox(height: 12),
            for (final type in partnerDocumentTypes)
              Card(
                child: ListTile(
                  leading: Icon(
                    uploaded.containsKey(type) ? Icons.check_circle : Icons.upload_file_outlined,
                    color: uploaded.containsKey(type) ? TaranColors.teal : null,
                  ),
                  title: Text(partnerDocumentLabel(type)),
                  subtitle: Text(
                    uploaded.containsKey(type)
                        ? 'Terunggah (${formatFileSize(uploaded[type]!.sizeBytes)})'
                        : 'Belum diunggah',
                  ),
                  trailing: _busyType == type
                      ? const SizedBox(width: 24, height: 24, child: CircularProgressIndicator(strokeWidth: 2))
                      : TextButton(
                          onPressed: (_busyType != null || !_profile.editable) ? null : () => _upload(type),
                          child: Text(uploaded.containsKey(type) ? 'Ganti' : 'Pilih berkas'),
                        ),
                ),
              ),
            if (_error != null)
              Padding(
                padding: const EdgeInsets.only(top: 8),
                child: Text(_error!, style: TextStyle(color: Theme.of(context).colorScheme.error)),
              ),
          ],
        ),
      ),
    );
  }
}
