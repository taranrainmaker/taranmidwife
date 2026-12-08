import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:taran_core/taran_core.dart';

import '../widgets/retry_view.dart';
import 'documents_page.dart';
import 'offerings_page.dart';
import 'profile_form_page.dart';

/// Pusat kelengkapan akun mitra: data profesi, dokumen, layanan/jadwal,
/// lalu pengajuan verifikasi.
class OnboardingPage extends StatefulWidget {
  const OnboardingPage({super.key});

  @override
  State<OnboardingPage> createState() => _OnboardingPageState();
}

class _OnboardingPageState extends State<OnboardingPage> {
  PartnerProfileData? _profile;
  PartnerOfferings? _offerings;
  String? _loadError;
  bool _loading = true;
  bool _submitting = false;
  String? _submitError;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final api = context.read<PartnerApi>();
    try {
      final results = await Future.wait<Object>([api.profile(), api.offerings()]);
      if (!mounted) return;
      setState(() {
        _profile = results[0] as PartnerProfileData;
        _offerings = results[1] as PartnerOfferings;
        _loadError = null;
        _loading = false;
      });
    } on ApiException catch (e) {
      if (mounted) {
        setState(() {
          _loadError = e.displayMessage;
          _loading = false;
        });
      }
    }
  }

  void _retry() {
    setState(() {
      _loading = true;
      _loadError = null;
    });
    _load();
  }

  Future<void> _open(Widget page) async {
    await Navigator.of(context).push(MaterialPageRoute<void>(builder: (_) => page));
    if (mounted) _load();
  }

  String _missingText(List<String> missing) {
    const fields = {
      'nik': 'NIK',
      'sip_number': 'nomor SIP',
      'sip_issuer': 'penerbit SIP',
      'sip_expires_on': 'masa berlaku SIP',
      'practice_area': 'wilayah praktik',
    };
    return missing.map((m) {
      if (m.startsWith('document:')) return partnerDocumentLabel(m.substring('document:'.length));
      return fields[m] ?? m;
    }).join(', ');
  }

  Future<void> _submit() async {
    final api = context.read<PartnerApi>();
    final auth = context.read<AuthController>();
    setState(() {
      _submitting = true;
      _submitError = null;
    });
    try {
      final updated = await api.submitVerification();
      if (!mounted) return;
      setState(() => _profile = updated);
      await auth.refreshUser();
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Pengajuan terkirim. Tim kami akan meninjau data Anda.')),
        );
      }
    } on ApiException catch (e) {
      if (mounted) {
        setState(() {
          _submitError = e.code == 'INCOMPLETE_PROFILE' && e.missing.isNotEmpty
              ? 'Belum lengkap: ${_missingText(e.missing)}.'
              : e.displayMessage;
        });
      }
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Kelengkapan akun')),
      body: SafeArea(child: _body()),
    );
  }

  Widget _body() {
    if (_loading) return const Center(child: CircularProgressIndicator());
    if (_loadError != null) return RetryView(message: _loadError!, onRetry: _retry);
    final p = _profile!;
    final o = _offerings!;
    final status = p.verificationStatus.toUpperCase();
    final docsDone = partnerDocumentTypes.length - p.missingDocuments.length;
    final lacking = [
      if (!o.hasServices) 'layanan',
      if (!o.hasAreas) 'wilayah',
      if (!o.hasSchedule) 'jadwal',
    ];
    return RefreshIndicator(
      onRefresh: _load,
      child: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          _StatusCard(status: status, reason: p.reviewReason),
          const SizedBox(height: 12),
          _StepTile(
            done: p.hasProfessionalData,
            title: 'Data profesi',
            subtitle: p.hasProfessionalData ? 'NIK, SIP, wilayah praktik terisi' : 'NIK, SIP, wilayah praktik belum lengkap',
            onTap: () => _open(ProfileFormPage(profile: p)),
          ),
          _StepTile(
            done: p.missingDocuments.isEmpty,
            title: 'Dokumen verifikasi',
            subtitle: '$docsDone dari ${partnerDocumentTypes.length} terunggah',
            onTap: () => _open(DocumentsPage(profile: p)),
          ),
          _StepTile(
            done: o.hasServices && o.hasAreas && o.hasSchedule,
            title: 'Layanan, wilayah, dan jadwal',
            subtitle: lacking.isEmpty ? 'Sudah diatur' : 'Belum: ${lacking.join(', ')}',
            onTap: () => _open(const OfferingsPage()),
          ),
          const SizedBox(height: 16),
          if (p.editable) ...[
            FilledButton(
              onPressed: (_submitting || !p.readyToSubmit) ? null : _submit,
              child: _submitting
                  ? const SizedBox(width: 20, height: 20, child: CircularProgressIndicator(strokeWidth: 2))
                  : Text(status == 'DRAFT' ? 'Ajukan verifikasi' : 'Ajukan ulang'),
            ),
            if (!p.readyToSubmit)
              const Padding(
                padding: EdgeInsets.only(top: 8),
                child: Text('Lengkapi data profesi dan keempat dokumen untuk dapat mengajukan.'),
              ),
          ] else
            Text(_lockedHint(status)),
          if (_submitError != null)
            Padding(
              padding: const EdgeInsets.only(top: 8),
              child: Text(_submitError!, style: TextStyle(color: Theme.of(context).colorScheme.error)),
            ),
        ],
      ),
    );
  }

  static String _lockedHint(String status) => switch (status) {
        'SUBMITTED' || 'IN_REVIEW' => 'Data Anda sedang ditinjau dan tidak dapat diubah sementara.',
        'APPROVED' => 'Data Anda disetujui. Menunggu aktivasi oleh admin.',
        'ACTIVE' => 'Akun Anda aktif. Layanan dan jadwal tetap dapat diatur.',
        'REJECTED' => 'Pengajuan ditolak. Hubungi admin TaranMidwife untuk informasi lebih lanjut.',
        'SUSPENDED' => 'Akun ditangguhkan. Hubungi admin TaranMidwife.',
        _ => '',
      };
}

class _StatusCard extends StatelessWidget {
  const _StatusCard({required this.status, this.reason});
  final String status;
  final String? reason;

  @override
  Widget build(BuildContext context) {
    final needsFix = status == 'NEEDS_CORRECTION';
    return Card(
      color: needsFix ? Theme.of(context).colorScheme.errorContainer : null,
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text('Status verifikasi'),
            const SizedBox(height: 4),
            Text(
              partnerStatusLabel(status),
              style: Theme.of(context).textTheme.titleLarge?.copyWith(fontWeight: FontWeight.bold),
            ),
            if (needsFix && reason != null && reason!.isNotEmpty) ...[
              const SizedBox(height: 8),
              const Text('Catatan peninjau:', style: TextStyle(fontWeight: FontWeight.w600)),
              Text(reason!),
            ],
          ],
        ),
      ),
    );
  }
}

class _StepTile extends StatelessWidget {
  const _StepTile({required this.done, required this.title, required this.subtitle, required this.onTap});
  final bool done;
  final String title;
  final String subtitle;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: ListTile(
        leading: Icon(
          done ? Icons.check_circle : Icons.radio_button_unchecked,
          color: done ? TaranColors.teal : null,
        ),
        title: Text(title),
        subtitle: Text(subtitle),
        trailing: const Icon(Icons.chevron_right),
        onTap: onTap,
      ),
    );
  }
}
