import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:provider/provider.dart';
import 'package:taran_core/taran_core.dart';
import 'package:taranmidwife_mitra/onboarding/document_picker.dart';
import 'package:taranmidwife_mitra/onboarding/onboarding_page.dart';

const _json = {'content-type': 'application/json'};

void main() {
  test('validateDocument: format dan ukuran', () {
    expect(validateDocument(type: 'SIP', filename: 'a.PDF', sizeBytes: 1000), isNull);
    expect(validateDocument(type: 'SIP', filename: 'a.docx', sizeBytes: 1000), isNotNull);
    expect(validateDocument(type: 'FACE_PHOTO', filename: 'a.pdf', sizeBytes: 1000), isNotNull);
    expect(validateDocument(type: 'FACE_PHOTO', filename: 'a.jpg', sizeBytes: 1000), isNull);
    expect(validateDocument(type: 'STR', filename: 'a.png', sizeBytes: partnerDocumentMaxBytes + 1), isNotNull);
    expect(validateDocument(type: 'STR', filename: 'tanpa-ekstensi', sizeBytes: 10), isNotNull);
    expect(validateDocument(type: 'STR', filename: 'a.png', sizeBytes: 0), isNotNull);
  });

  testWidgets('hub onboarding menampilkan status, catatan peninjau, dan kekurangan', (tester) async {
    final client = MockClient((req) async {
      if (req.url.path.endsWith('/midwife/profile')) {
        return http.Response(
          '{"data":{"verification_status":"NEEDS_CORRECTION","nik":"************3456",'
          '"sip_number":"SIP-1","sip_issuer":"Dinkes","sip_expires_on":"2027-12-31",'
          '"practice_area":"Lima Puluh","review_reason":"Foto buram",'
          '"documents":[{"type":"SIP","mime":"application/pdf","size_bytes":1000}]}}',
          200,
          headers: _json,
        );
      }
      if (req.url.path.endsWith('/midwife/offerings')) {
        return http.Response(
          '{"data":{"accepting_requests":false,"service_ids":[],"area_ids":[],"availability":[],"service_point":null}}',
          200,
          headers: _json,
        );
      }
      return http.Response('{"message":"tidak ada"}', 404, headers: _json);
    });
    final tokens = MemoryTokenStore();
    final api = ApiClient(baseUrl: 'https://x.test/api/v1', tokens: tokens, httpClient: client);
    final auth = AuthController(api, tokens);

    await tester.pumpWidget(
      MultiProvider(
        providers: [
          Provider<ApiClient>.value(value: api),
          Provider<PartnerApi>.value(value: PartnerApi(api)),
          ChangeNotifierProvider<AuthController>.value(value: auth),
        ],
        child: const MaterialApp(home: OnboardingPage()),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Perlu perbaikan'), findsOneWidget);
    expect(find.text('Foto buram'), findsOneWidget);
    expect(find.text('1 dari 4 terunggah'), findsOneWidget);
    expect(find.text('Belum: layanan, wilayah, jadwal'), findsOneWidget);
    // Belum lengkap: tombol ajukan nonaktif.
    final button = tester.widget<FilledButton>(find.byType(FilledButton));
    expect(button.onPressed, isNull);
  });
}
