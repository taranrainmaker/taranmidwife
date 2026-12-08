import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:taran_core/taran_core.dart';

import '../booking_actions.dart';

import 'profile_tab.dart';
import 'tasks_tab.dart';

class HomeShell extends StatefulWidget {
  const HomeShell({super.key});

  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> {
  late int _index;

  @override
  void initState() {
    super.initState();
    // Mitra yang belum aktif dibawa langsung ke tab Akun untuk melengkapi data.
    final status = context.read<AuthController>().user?.verificationStatus;
    _index = isPartnerActive(status) ? 0 : 1;
  }

  @override
  Widget build(BuildContext context) {
    const pages = <Widget>[TasksTab(), ProfileTab()];
    return Scaffold(
      appBar: AppBar(title: const Text('TaranMidwife Mitra')),
      body: pages[_index],
      bottomNavigationBar: NavigationBar(
        selectedIndex: _index,
        onDestinationSelected: (i) => setState(() => _index = i),
        destinations: const [
          NavigationDestination(
            icon: Icon(Icons.assignment_outlined),
            selectedIcon: Icon(Icons.assignment),
            label: 'Tugas',
          ),
          NavigationDestination(
            icon: Icon(Icons.person_outline),
            selectedIcon: Icon(Icons.person),
            label: 'Akun',
          ),
        ],
      ),
    );
  }
}
