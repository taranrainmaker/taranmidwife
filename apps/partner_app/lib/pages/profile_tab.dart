import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:taran_core/taran_core.dart';

import '../booking_actions.dart';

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
          subtitle: Text(active ? 'Aktif' : '${user?.verificationStatus ?? 'Belum diverifikasi'}'),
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
