import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:taran_core/taran_core.dart';

import '../booking_actions.dart';
import '../onboarding/offerings_page.dart';
import '../onboarding/onboarding_page.dart';

Future<void> _openAndRefresh(BuildContext context, Widget page) async {
  final auth = context.read<AuthController>();
  await Navigator.of(context).push(MaterialPageRoute<void>(builder: (_) => page));
  await auth.refreshUser();
}

class ProfileTab extends StatelessWidget {
  const ProfileTab({super.key});

  @override
  Widget build(BuildContext context) {
    final user = context.watch<AuthController>().user;
    final active = isPartnerActive(user?.verificationStatus);
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        ListTile(
          leading: const Icon(Icons.person),
          title: Text(user?.name ?? '-'),
          subtitle: Text(user?.email ?? '-'),
        ),
        ListTile(
          leading: Icon(active ? Icons.verified_outlined : Icons.pending_outlined),
          title: const Text('Status akun mitra'),
          subtitle: Text(partnerStatusLabel(user?.verificationStatus)),
        ),
        ListTile(
          leading: const Icon(Icons.fact_check_outlined),
          title: const Text('Kelengkapan dan verifikasi'),
          subtitle: const Text('Data profesi, dokumen, pengajuan'),
          trailing: const Icon(Icons.chevron_right),
          onTap: () => _openAndRefresh(context, const OnboardingPage()),
        ),
        ListTile(
          leading: const Icon(Icons.event_available_outlined),
          title: const Text('Layanan, wilayah, dan jadwal'),
          trailing: const Icon(Icons.chevron_right),
          onTap: () => _openAndRefresh(context, const OfferingsPage()),
        ),
        const SizedBox(height: 16),
        OutlinedButton(
          onPressed: () => context.read<AuthController>().logout(),
          child: const Text('Keluar'),
        ),
      ],
    );
  }
}
