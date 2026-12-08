import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:taran_core/taran_core.dart';

/// Formulir data profesi mitra (NIK, SIP, wilayah praktik).
class ProfileFormPage extends StatefulWidget {
  const ProfileFormPage({super.key, required this.profile});
  final PartnerProfileData profile;

  @override
  State<ProfileFormPage> createState() => _ProfileFormPageState();
}

class _ProfileFormPageState extends State<ProfileFormPage> {
  final _form = GlobalKey<FormState>();
  late final TextEditingController _nik = TextEditingController();
  late final TextEditingController _sipNumber = TextEditingController(text: widget.profile.sipNumber ?? '');
  late final TextEditingController _sipIssuer = TextEditingController(text: widget.profile.sipIssuer ?? '');
  late final TextEditingController _expires = TextEditingController(text: widget.profile.sipExpiresOn ?? '');
  late final TextEditingController _area = TextEditingController(text: widget.profile.practiceArea ?? '');
  bool _busy = false;
  String? _error;

  @override
  void dispose() {
    _nik.dispose();
    _sipNumber.dispose();
    _sipIssuer.dispose();
    _expires.dispose();
    _area.dispose();
    super.dispose();
  }

  static String _ymd(DateTime d) =>
      '${d.year.toString().padLeft(4, '0')}-${d.month.toString().padLeft(2, '0')}-${d.day.toString().padLeft(2, '0')}';

  Future<void> _pickDate() async {
    final now = DateTime.now();
    final tomorrow = DateTime(now.year, now.month, now.day).add(const Duration(days: 1));
    final initial = DateTime.tryParse(_expires.text);
    final picked = await showDatePicker(
      context: context,
      firstDate: tomorrow,
      lastDate: DateTime(now.year + 15),
      initialDate: (initial != null && !initial.isBefore(tomorrow)) ? initial : tomorrow,
      helpText: 'Masa berlaku SIP',
    );
    if (picked != null) setState(() => _expires.text = _ymd(picked));
  }

  Future<void> _save() async {
    if (!_form.currentState!.validate()) return;
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await context.read<PartnerApi>().saveProfile(
            nik: _nik.text.trim(),
            sipNumber: _sipNumber.text.trim(),
            sipIssuer: _sipIssuer.text.trim(),
            sipExpiresOn: _expires.text.trim(),
            practiceArea: _area.text.trim(),
          );
      if (mounted) Navigator.of(context).pop(true);
    } on ApiException catch (e) {
      if (mounted) setState(() => _error = e.displayMessage);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  String? _required(String? v, String label) =>
      (v == null || v.trim().isEmpty) ? '$label wajib diisi' : null;

  @override
  Widget build(BuildContext context) {
    final p = widget.profile;
    final hasNik = (p.nikMasked ?? '').isNotEmpty;
    return Scaffold(
      appBar: AppBar(title: const Text('Data profesi')),
      body: SafeArea(
        child: Form(
          key: _form,
          child: ListView(
            padding: const EdgeInsets.all(16),
            children: [
              if (!p.editable)
                const Card(
                  child: Padding(
                    padding: EdgeInsets.all(12),
                    child: Text('Data tidak dapat diubah pada status ini.'),
                  ),
                ),
              TextFormField(
                controller: _nik,
                enabled: p.editable,
                keyboardType: TextInputType.number,
                maxLength: 16,
                decoration: InputDecoration(
                  labelText: 'NIK (16 digit)',
                  helperText: hasNik
                      ? 'Tersimpan: ${p.nikMasked}. Kosongkan bila tidak diubah.'
                      : 'Hanya dipakai untuk verifikasi, disamarkan di tampilan.',
                ),
                validator: (v) {
                  final t = (v ?? '').trim();
                  if (t.isEmpty) return hasNik ? null : 'NIK wajib diisi';
                  return RegExp(r'^\d{16}$').hasMatch(t) ? null : 'NIK harus 16 digit angka';
                },
              ),
              const SizedBox(height: 8),
              TextFormField(
                controller: _sipNumber,
                enabled: p.editable,
                maxLength: 60,
                decoration: const InputDecoration(labelText: 'Nomor SIP'),
                validator: (v) => _required(v, 'Nomor SIP'),
              ),
              const SizedBox(height: 8),
              TextFormField(
                controller: _sipIssuer,
                enabled: p.editable,
                maxLength: 120,
                decoration: const InputDecoration(labelText: 'Penerbit SIP (mis. Dinas Kesehatan)'),
                validator: (v) => _required(v, 'Penerbit SIP'),
              ),
              const SizedBox(height: 8),
              TextFormField(
                controller: _expires,
                enabled: p.editable,
                readOnly: true,
                onTap: p.editable ? _pickDate : null,
                decoration: const InputDecoration(
                  labelText: 'SIP berlaku sampai',
                  suffixIcon: Icon(Icons.calendar_today_outlined),
                ),
                validator: (v) => _required(v, 'Masa berlaku SIP'),
              ),
              const SizedBox(height: 16),
              TextFormField(
                controller: _area,
                enabled: p.editable,
                maxLength: 120,
                decoration: const InputDecoration(
                  labelText: 'Wilayah praktik',
                  helperText: 'Mis. kecamatan atau desa tempat Anda berpraktik.',
                ),
                validator: (v) => _required(v, 'Wilayah praktik'),
              ),
              if (_error != null) ...[
                const SizedBox(height: 8),
                Text(_error!, style: TextStyle(color: Theme.of(context).colorScheme.error)),
              ],
              const SizedBox(height: 16),
              FilledButton(
                onPressed: (_busy || !p.editable) ? null : _save,
                child: _busy
                    ? const SizedBox(width: 20, height: 20, child: CircularProgressIndicator(strokeWidth: 2))
                    : const Text('Simpan'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
