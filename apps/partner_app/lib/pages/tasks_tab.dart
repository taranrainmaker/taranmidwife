import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:taran_core/taran_core.dart';

import '../booking_actions.dart';
import '../onboarding/onboarding_page.dart';
import '../widgets/retry_view.dart';

class TasksTab extends StatefulWidget {
  const TasksTab({super.key});

  @override
  State<TasksTab> createState() => _TasksTabState();
}

class _TasksTabState extends State<TasksTab> {
  List<BookingItem>? _items;
  String? _error;
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    try {
      final r = await context.read<ApiClient>().send('GET', '/bookings', query: {'per_page': '50'});
      final list = (r['data'] as List? ?? const [])
          .map((e) => BookingItem.fromJson(e as Map<String, dynamic>))
          .toList();
      if (mounted) {
        setState(() {
          _items = list;
          _error = null;
          _loading = false;
        });
      }
    } on ApiException catch (e) {
      if (mounted) {
        setState(() {
          _error = e.displayMessage;
          _loading = false;
        });
      }
    }
  }

  void _retry() {
    setState(() {
      _loading = true;
      _error = null;
    });
    _load();
  }

  @override
  Widget build(BuildContext context) {
    if (_loading) return const Center(child: CircularProgressIndicator());
    if (_error != null) return RetryView(message: _error!, onRetry: _retry);
    final user = context.watch<AuthController>().user;
    final active = isPartnerActive(user?.verificationStatus);
    final items = _items ?? const <BookingItem>[];
    return RefreshIndicator(
      onRefresh: _load,
      child: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          if (!active)
            Card(
              color: Theme.of(context).colorScheme.errorContainer,
              child: Padding(
                padding: const EdgeInsets.all(12),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Akun mitra Anda belum aktif (${partnerStatusLabel(user?.verificationStatus)}). '
                      'Anda belum dapat menerima atau memulai tugas.',
                    ),
                    const SizedBox(height: 8),
                    OutlinedButton(
                      onPressed: () async {
                        final auth = context.read<AuthController>();
                        await Navigator.of(context).push(
                          MaterialPageRoute<void>(builder: (_) => const OnboardingPage()),
                        );
                        await auth.refreshUser();
                      },
                      child: const Text('Lengkapi akun'),
                    ),
                  ],
                ),
              ),
            ),
          if (items.isEmpty)
            const Padding(
              padding: EdgeInsets.all(32),
              child: Center(child: Text('Belum ada tugas. Tarik ke bawah untuk memuat ulang.')),
            ),
          for (final b in items)
            Card(
              child: ListTile(
                title: Text('${b.service ?? 'Layanan'} · ${b.code}'),
                subtitle: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(formatWib(b.scheduledStart)),
                    StatusBadge(b.status),
                  ],
                ),
                onTap: () => showModalBottomSheet<void>(
                  context: context,
                  isScrollControlled: true,
                  builder: (_) => _TaskSheet(booking: b, active: active, onChanged: _load),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _TaskSheet extends StatefulWidget {
  const _TaskSheet({required this.booking, required this.active, required this.onChanged});
  final BookingItem booking;
  final bool active;
  final Future<void> Function() onChanged;

  @override
  State<_TaskSheet> createState() => _TaskSheetState();
}

class _TaskSheetState extends State<_TaskSheet> {
  bool _busy = false;
  String? _error;

  Future<void> _run(PartnerAction a) async {
    if (a == PartnerAction.decline) {
      final ok = await showDialog<bool>(
        context: context,
        builder: (ctx) => AlertDialog(
          title: const Text('Tolak tugas ini?'),
          content: const Text('Pesanan akan ditawarkan ke bidan lain.'),
          actions: [
            TextButton(onPressed: () => Navigator.of(ctx).pop(false), child: const Text('Kembali')),
            FilledButton(onPressed: () => Navigator.of(ctx).pop(true), child: const Text('Tolak')),
          ],
        ),
      );
      if (ok != true || !mounted) return;
    }
    setState(() {
      _busy = true;
      _error = null;
    });
    final api = context.read<ApiClient>();
    final navigator = Navigator.of(context);
    try {
      await api.send('POST', '/midwife/bookings/${widget.booking.id}/${actionPath(a)}');
      navigator.pop();
      await widget.onChanged();
    } on ApiException catch (e) {
      if (mounted) {
        setState(() {
          _error = e.displayMessage;
          _busy = false;
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final b = widget.booking;
    final actions = actionsFor(b.status);
    return SafeArea(
      child: Padding(
        padding: EdgeInsets.fromLTRB(16, 16, 16, 16 + MediaQuery.of(context).viewInsets.bottom),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(b.service ?? 'Layanan', style: Theme.of(context).textTheme.titleLarge),
            const SizedBox(height: 4),
            Text('Kode: ${b.code}'),
            Text('Jadwal: ${formatWib(b.scheduledStart)}'),
            if (b.area != null) Text('Wilayah: ${b.area}'),
            if (b.addressLine != null) Text('Alamat: ${b.addressLine}'),
            if (b.landmark != null) Text('Patokan: ${b.landmark}'),
            if (b.contactPhone != null) Text('Kontak: ${b.contactPhone}'),
            Text('Biaya: ${formatRupiah(b.priceAmount)}'),
            const SizedBox(height: 8),
            StatusBadge(b.status),
            if (_error != null) ...[
              const SizedBox(height: 8),
              Text(_error!, style: TextStyle(color: Theme.of(context).colorScheme.error)),
            ],
            for (final a in actions) ...[
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                child: a == PartnerAction.decline
                    ? OutlinedButton(
                        onPressed: _busy ? null : () => _run(a),
                        child: Text(actionLabel(a)),
                      )
                    : FilledButton(
                        onPressed: (_busy || (actionNeedsActive(a) && !widget.active)) ? null : () => _run(a),
                        child: Text(actionLabel(a)),
                      ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}
