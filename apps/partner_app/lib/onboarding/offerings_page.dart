import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:taran_core/taran_core.dart';

import '../widgets/retry_view.dart';

/// Layanan, wilayah, jadwal mingguan, dan titik layanan mitra. Boleh diubah
/// kapan saja (server tidak mengunci penawaran berdasarkan status verifikasi).
class OfferingsPage extends StatefulWidget {
  const OfferingsPage({super.key});

  @override
  State<OfferingsPage> createState() => _OfferingsPageState();
}

class _OfferingsPageState extends State<OfferingsPage> {
  final _lat = TextEditingController();
  final _lng = TextEditingController();
  final _radius = TextEditingController();

  List<ServiceItem>? _services;
  List<AreaItem>? _areas;
  PartnerOfferings _o = const PartnerOfferings();
  bool _loading = true;
  bool _saving = false;
  String? _loadError;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void dispose() {
    _lat.dispose();
    _lng.dispose();
    _radius.dispose();
    super.dispose();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _loadError = null;
    });
    final api = context.read<PartnerApi>();
    try {
      final results = await Future.wait<Object>([api.services(), api.areas(), api.offerings()]);
      if (!mounted) return;
      final o = results[2] as PartnerOfferings;
      setState(() {
        _services = results[0] as List<ServiceItem>;
        _areas = results[1] as List<AreaItem>;
        _o = o;
        _lat.text = o.servicePoint?.lat.toString() ?? '';
        _lng.text = o.servicePoint?.lng.toString() ?? '';
        _radius.text = o.servicePoint?.radiusKm.toString() ?? '';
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

  /// Membaca isian titik layanan. Kosong semua berarti tanpa titik layanan;
  /// terisi sebagian atau di luar rentang menghasilkan pesan galat.
  ({ServicePoint? point, String? error}) _readServicePoint() {
    final lat = _lat.text.trim();
    final lng = _lng.text.trim();
    final radius = _radius.text.trim();
    if (lat.isEmpty && lng.isEmpty && radius.isEmpty) return (point: null, error: null);
    final la = double.tryParse(lat.replaceAll(',', '.'));
    final ln = double.tryParse(lng.replaceAll(',', '.'));
    final r = int.tryParse(radius);
    if (la == null || ln == null || r == null) {
      return (point: null, error: 'Isi lintang, bujur, dan radius dengan angka, atau kosongkan semuanya.');
    }
    if (la < -90 || la > 90) return (point: null, error: 'Lintang harus antara -90 dan 90.');
    if (ln < -180 || ln > 180) return (point: null, error: 'Bujur harus antara -180 dan 180.');
    if (r < 1 || r > 100) return (point: null, error: 'Radius harus 1–100 km.');
    return (point: ServicePoint(lat: la, lng: ln, radiusKm: r), error: null);
  }

  Future<void> _save() async {
    final sp = _readServicePoint();
    if (sp.error != null) {
      setState(() => _error = sp.error);
      return;
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    final toSave = sp.point == null ? _o.copyWith(clearServicePoint: true) : _o.copyWith(servicePoint: sp.point);
    try {
      final saved = await context.read<PartnerApi>().saveOfferings(toSave);
      if (!mounted) return;
      setState(() => _o = saved);
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Pengaturan tersimpan.')));
    } on ApiException catch (e) {
      if (mounted) setState(() => _error = e.displayMessage);
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  void _toggleSet(Set<String> current, String id, bool on, void Function(Set<String>) assign) {
    final next = {...current};
    on ? next.add(id) : next.remove(id);
    setState(() => assign(next));
  }

  void _toggleHour(int weekday, int hour, bool on) {
    final next = {for (final e in _o.availability.entries) e.key: {...e.value}};
    final hours = next.putIfAbsent(weekday, () => <int>{});
    on ? hours.add(hour) : hours.remove(hour);
    setState(() => _o = _o.copyWith(availability: next));
  }

  static String _hourLabel(int h) => '${h.toString().padLeft(2, '0')}:00';

  Widget _section(String title, {String? hint}) => Padding(
        padding: const EdgeInsets.only(top: 20, bottom: 8),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(title, style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold)),
            if (hint != null) Text(hint, style: Theme.of(context).textTheme.bodySmall),
          ],
        ),
      );

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Layanan dan jadwal')),
      body: SafeArea(child: _body()),
    );
  }

  Widget _body() {
    if (_loading) return const Center(child: CircularProgressIndicator());
    if (_loadError != null) return RetryView(message: _loadError!, onRetry: _load);
    final services = _services ?? const <ServiceItem>[];
    final areas = _areas ?? const <AreaItem>[];
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        SwitchListTile(
          contentPadding: EdgeInsets.zero,
          title: const Text('Terima permintaan baru'),
          subtitle: const Text('Matikan bila Anda sedang tidak bertugas.'),
          value: _o.acceptingRequests,
          onChanged: (v) => setState(() => _o = _o.copyWith(acceptingRequests: v)),
        ),
        _section('Layanan yang Anda berikan'),
        if (services.isEmpty) const Text('Belum ada layanan aktif. Hubungi admin.'),
        for (final s in services)
          CheckboxListTile(
            contentPadding: EdgeInsets.zero,
            controlAffinity: ListTileControlAffinity.leading,
            title: Text(s.name),
            subtitle: Text(formatRupiah(s.priceAmount)),
            value: _o.serviceIds.contains(s.id),
            onChanged: (v) => _toggleSet(_o.serviceIds, s.id, v ?? false, (n) => _o = _o.copyWith(serviceIds: n)),
          ),
        _section('Wilayah layanan'),
        if (areas.isEmpty) const Text('Belum ada wilayah aktif. Hubungi admin.'),
        for (final a in areas)
          CheckboxListTile(
            contentPadding: EdgeInsets.zero,
            controlAffinity: ListTileControlAffinity.leading,
            title: Text(a.name),
            value: _o.areaIds.contains(a.id),
            onChanged: (v) => _toggleSet(_o.areaIds, a.id, v ?? false, (n) => _o = _o.copyWith(areaIds: n)),
          ),
        _section('Jadwal mingguan', hint: 'Pilih jam mulai kunjungan yang Anda bersedia (WIB).'),
        for (final day in partnerWeekdays)
          Padding(
            padding: const EdgeInsets.only(bottom: 8),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(day.name, style: const TextStyle(fontWeight: FontWeight.w600)),
                Wrap(
                  spacing: 8,
                  children: [
                    for (final h in partnerSlotHours)
                      FilterChip(
                        label: Text(_hourLabel(h)),
                        selected: _o.availability[day.weekday]?.contains(h) ?? false,
                        onSelected: (v) => _toggleHour(day.weekday, h, v),
                      ),
                  ],
                ),
              ],
            ),
          ),
        _section(
          'Titik layanan',
          hint: 'Lokasi dasar Anda dan jarak maksimal kunjungan. Dipakai untuk mencocokkan pesanan terdekat. '
              'Kosongkan semua bila tidak ingin dibatasi.',
        ),
        Row(
          children: [
            Expanded(
              child: TextField(
                controller: _lat,
                keyboardType: const TextInputType.numberWithOptions(decimal: true, signed: true),
                decoration: const InputDecoration(labelText: 'Lintang'),
              ),
            ),
            const SizedBox(width: 8),
            Expanded(
              child: TextField(
                controller: _lng,
                keyboardType: const TextInputType.numberWithOptions(decimal: true, signed: true),
                decoration: const InputDecoration(labelText: 'Bujur'),
              ),
            ),
          ],
        ),
        const SizedBox(height: 8),
        TextField(
          controller: _radius,
          keyboardType: TextInputType.number,
          decoration: const InputDecoration(labelText: 'Radius (km, 1–100)'),
        ),
        if (_error != null)
          Padding(
            padding: const EdgeInsets.only(top: 12),
            child: Text(_error!, style: TextStyle(color: Theme.of(context).colorScheme.error)),
          ),
        const SizedBox(height: 16),
        FilledButton(
          onPressed: _saving ? null : _save,
          child: _saving
              ? const SizedBox(width: 20, height: 20, child: CircularProgressIndicator(strokeWidth: 2))
              : const Text('Simpan'),
        ),
      ],
    );
  }
}
