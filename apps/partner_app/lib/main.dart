import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:taran_core/taran_core.dart';

import 'config.dart';
import 'onboarding/document_picker.dart';
import 'onboarding/file_picker_document_picker.dart';
import 'pages/auth_page.dart';
import 'pages/home_shell.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  final tokens = SecureTokenStore();
  final api = ApiClient(baseUrl: AppConfig.apiBaseUrl, tokens: tokens);
  final auth = AuthController(api, tokens);
  runApp(PartnerApp(api: api, auth: auth));
}

class PartnerApp extends StatelessWidget {
  const PartnerApp({super.key, required this.api, required this.auth});
  final ApiClient api;
  final AuthController auth;

  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [
        Provider<ApiClient>.value(value: api),
        Provider<PartnerApi>.value(value: PartnerApi(api)),
        Provider<DocumentPicker>.value(value: const FilePickerDocumentPicker()),
        ChangeNotifierProvider<AuthController>.value(value: auth),
      ],
      child: MaterialApp(
        title: 'TaranMidwife Mitra',
        debugShowCheckedModeBanner: false,
        theme: taranTheme(),
        home: const AuthGate(),
      ),
    );
  }
}

class AuthGate extends StatefulWidget {
  const AuthGate({super.key});

  @override
  State<AuthGate> createState() => _AuthGateState();
}

class _AuthGateState extends State<AuthGate> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) context.read<AuthController>().bootstrap();
    });
  }

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthController>();
    switch (auth.status) {
      case AuthStatus.unknown:
        return const Scaffold(body: Center(child: CircularProgressIndicator()));
      case AuthStatus.signedOut:
        return const AuthPage();
      case AuthStatus.signedIn:
        if (auth.user?.role != 'partner') return const WrongRolePage();
        return const HomeShell();
    }
  }
}

class WrongRolePage extends StatelessWidget {
  const WrongRolePage({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              const Text(
                'Akun ini bukan akun mitra. Gunakan aplikasi TaranMidwife untuk akun pasien.',
                textAlign: TextAlign.center,
              ),
              const SizedBox(height: 16),
              FilledButton(
                onPressed: () => context.read<AuthController>().logout(),
                child: const Text('Keluar'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
